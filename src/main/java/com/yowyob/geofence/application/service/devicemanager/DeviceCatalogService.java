package com.yowyob.geofence.application.service.devicemanager;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.exception.DeviceManagerException;
import com.yowyob.geofence.domain.exception.VendorApiException;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorAuth;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorSettings;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.DeviceModel;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDevice;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDeviceView;
import com.yowyob.geofence.domain.model.devicemanager.ModelMeasure;
import com.yowyob.geofence.domain.model.devicemanager.SensorReading;
import com.yowyob.geofence.domain.model.devicemanager.VendorResponse;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort.DeviceFilter;
import com.yowyob.geofence.domain.port.out.VendorApiPort;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.security.SecureRandom;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Administration of connectors, sensor models and sensors (superAdmin). */
@Service
public class DeviceCatalogService {

    public static final int MIN_INTERVAL_SECONDS = 30;
    public static final int MAX_INTERVAL_SECONDS = 86_400;
    private static final int MAX_IMPORT = 1000;
    private static final int MAX_MEASURES = 30;
    private static final int MAX_SHOWN_CHARS = 20_000;
    private static final String DEMO_URL = "demo://capteurs";

    private final DeviceManagerPersistencePort persistence;
    private final VendorApiPort vendor_api;
    private final ObjectMapper json = new ObjectMapper();

    public DeviceCatalogService(DeviceManagerPersistencePort persistence, VendorApiPort vendor_api) {
        this.persistence = persistence;
        this.vendor_api = vendor_api;
    }

    // ------------------------------------------------------------------ connectors

    /** Connector as typed in the form; a {@code null} secret keeps the stored one. */
    public record ConnectorDraft(
            String name, DeviceConnector.Mode mode, String baseUrl, ConnectorSettings settings,
            ConnectorAuth auth, Integer pollIntervalSeconds, Boolean active
    ) {
    }

    public List<DeviceConnector> listConnectors() {
        return persistence.findConnectors();
    }

    public DeviceConnector createConnector(ConnectorDraft draft) {
        DeviceConnector connector = build(draft, null);
        validate(connector);
        persistence.insertConnector(connector);
        return connector;
    }

    public DeviceConnector updateConnector(UUID id, ConnectorDraft draft) {
        DeviceConnector connector = build(draft, requireConnector(id));
        validate(connector);
        persistence.updateConnector(connector);
        return requireConnector(id);
    }

    public void deleteConnector(UUID id) {
        requireConnector(id);
        if (persistence.findModels().stream().anyMatch(model -> model.connectorId().equals(id))) {
            throw DeviceManagerException.conflict("CONNECTOR_IN_USE",
                    "Des modèles utilisent ce connecteur. Supprimez-les d'abord.");
        }
        persistence.deleteConnector(id);
    }

    /** Invalidates the previous push address. */
    public DeviceConnector renewReceptionToken(UUID id) {
        DeviceConnector c = requireConnector(id);
        persistence.updateConnector(new DeviceConnector(c.id(), c.name(), c.mode(), c.baseUrl(), c.settings(),
                c.auth() == null ? ConnectorAuth.none() : c.auth(), c.pollIntervalSeconds(), c.active(), newToken(),
                null, null, 0, c.nextPollAt(), c.createdAt(), Instant.now()));
        return requireConnector(id);
    }

    public DeviceConnector requireConnector(UUID id) {
        return persistence.findConnector(id).orElseThrow(() ->
                DeviceManagerException.notFound("CONNECTOR_NOT_FOUND", "Connecteur introuvable."));
    }

    private DeviceConnector build(ConnectorDraft draft, DeviceConnector stored) {
        ConnectorAuth auth = draft.auth() == null || draft.auth().type() == null ? ConnectorAuth.none() : draft.auth();
        String url = blankToNull(draft.baseUrl());
        if (auth.type() != ConnectorAuth.Type.NONE && isBlank(auth.secret())) {
            ConnectorAuth known = stored == null ? null : stored.auth();
            if (known == null || isBlank(known.secret())) {
                throw new IllegalArgumentException("Le secret d'authentification est requis.");
            }
            // The stored secret must not be sent to an address it was not entered for.
            if (known.type() != auth.type() || !Objects.equals(host(url), host(stored.baseUrl()))
                    || !Objects.equals(blankToNull(auth.loginPath()), blankToNull(known.loginPath()))) {
                throw new IllegalArgumentException(
                        "L'adresse ou le mode de connexion a changé : ressaisissez le secret d'authentification.");
            }
            auth = auth.withSecret(known.secret());
        }
        Instant now = Instant.now();
        ConnectorSettings settings = draft.settings() == null
                ? new ConnectorSettings(null, null, null, null, null, null, null, null, null)
                : draft.settings();
        return new DeviceConnector(
                stored == null ? UUID.randomUUID() : stored.id(),
                draft.name() == null ? null : draft.name().trim(),
                draft.mode() == null ? DeviceConnector.Mode.PULL : draft.mode(),
                url, settings, auth,
                draft.pollIntervalSeconds() == null ? 300 : draft.pollIntervalSeconds(),
                draft.active() == null || draft.active(),
                stored == null ? newToken() : stored.receptionToken(),
                null, null, 0, now, stored == null ? now : stored.createdAt(), now
        );
    }

    private static void validate(DeviceConnector connector) {
        requireText(connector.name(), "Le nom du connecteur est requis.");
        ConnectorSettings s = connector.settings();
        for (String path : new String[] {s.devicesRecordsPath(), s.devicesIdPath(), s.devicesNamePath(),
                s.recordsPath() == null ? null : s.recordsPath().replace("{id}", "id"),
                s.recordDeviceIdPath(), s.timestampPath()}) {
            JsonPathReader.validate(path);
        }
        validateZone(s.timezone());
        boolean id_in_records = s.recordsPath() != null && s.recordsPath().contains("{id}");
        if (connector.mode() == DeviceConnector.Mode.PUSH) {
            if (isBlank(s.recordDeviceIdPath()) && !id_in_records) {
                throw new IllegalArgumentException(
                        "Indiquez où se trouve l'identifiant du capteur dans les données envoyées par le fabricant.");
            }
            return;
        }
        validateAccess(connector);
        requireText(s.dataPath(), "L'adresse de lecture des mesures est requise.");
        if (s.sharedDataCall() && isBlank(s.recordDeviceIdPath()) && !id_in_records) {
            throw new IllegalArgumentException("L'adresse de lecture des mesures doit contenir {id}, "
                    + "ou l'identifiant du capteur doit être indiqué dans chaque relevé.");
        }
        if (connector.pollIntervalSeconds() < MIN_INTERVAL_SECONDS
                || connector.pollIntervalSeconds() > MAX_INTERVAL_SECONDS) {
            throw new IllegalArgumentException("La fréquence de lecture doit être comprise entre 30 secondes et 24 heures.");
        }
    }

    /** What is needed to call the API, whatever is done with the answer. */
    private static void validateAccess(DeviceConnector connector) {
        requireText(connector.baseUrl(), "L'adresse de l'API est requise.");
        if (!connector.baseUrl().matches("(?i)(https?|demo)://.+")) {
            throw new IllegalArgumentException("L'adresse de l'API doit commencer par https:// ou http://.");
        }
        ConnectorAuth auth = connector.auth();
        switch (auth.type()) {
            case HEADER_KEY -> {
                if (isBlank(auth.name()) || !auth.name().matches("[A-Za-z0-9!#$%&'*+.^_`|~-]+")) {
                    throw new IllegalArgumentException("Le nom de l'en-tête ou du paramètre est requis.");
                }
            }
            case QUERY_KEY -> requireText(auth.name(), "Le nom de l'en-tête ou du paramètre est requis.");
            case BASIC -> requireText(auth.name(), "L'identifiant du compte fabricant est requis.");
            case LOGIN, OAUTH2 -> {
                requireText(auth.name(), "L'identifiant du compte fabricant est requis.");
                requireText(auth.loginPath(), "L'adresse de connexion est requise.");
                JsonPathReader.validate(auth.tokenPath());
            }
            default -> {
                // Nothing more to provide.
            }
        }
        if (auth.secret() != null && auth.secret().chars().anyMatch(c -> c < 32)) {
            throw new IllegalArgumentException("Le secret d'authentification contient un caractère interdit.");
        }
    }

    // ------------------------------------------------------------------ test

    /**
     * What a test shows, successful or not.
     *
     * @param fields   path and sample value of everything that can be mapped
     * @param lists    paths of the lists found in the answer
     * @param devices  sensors found, when testing the list endpoint
     * @param measures value obtained for each measure of the model being written
     */
    public record TestReport(
            boolean ok, String error, Long durationMs, String response, Map<String, Object> fields, List<String> lists,
            List<RemoteDevice> devices, Map<String, Object> measures, Instant measuredAt, Integer battery, Integer records
    ) {
    }

    public record RemoteDevice(String externalId, String name, boolean known) {
    }

    /** Lists the sensors of the account with an unsaved connector. */
    public TestReport testDevices(ConnectorDraft draft, UUID stored_id) {
        DeviceConnector connector = build(draft, stored_id == null ? null : requireConnector(stored_id));
        validateAccess(connector);
        requireText(connector.settings().devicesPath(), "L'adresse de la liste des capteurs est requise.");
        try {
            VendorResponse response = vendor_api.get(connector, connector.settings().devicesPath(), null, null);
            List<Object> items = JsonPathReader.readList(response.body(), connector.settings().devicesRecordsPath());
            Object sample = items.isEmpty() ? response.body() : items.get(0);
            List<RemoteDevice> devices = remoteDevices(connector, response.body(), Set.of());
            return new TestReport(true, null, response.durationMs(), shown(response.body()), JsonPathReader.leaves(sample),
                    JsonPathReader.listPaths(response.body()), devices, Map.of(), null, null, items.size());
        } catch (VendorApiException e) {
            return failure(e.getMessage());
        }
    }

    /**
     * Reads measurements with an unsaved connector and, optionally, an unsaved list of measures.
     *
     * @param sample JSON pasted by the superAdmin, used instead of a call (push, or no access yet)
     */
    public TestReport testData(
            ConnectorDraft draft, UUID stored_id, String external_id, String sample,
            List<ModelMeasure> measures, String battery_path
    ) {
        Object body;
        Long duration = null;
        DeviceConnector connector;
        if (!isBlank(sample)) {
            connector = sampleConnector(draft);
            try {
                body = json.readValue(sample, Object.class);
            } catch (JsonProcessingException e) {
                return failure("L'exemple collé n'est pas du JSON valide.");
            }
        } else {
            connector = build(draft, stored_id == null ? null : requireConnector(stored_id));
            validateAccess(connector);
            requireText(connector.settings().dataPath(), "L'adresse de lecture des mesures est requise.");
            if (!connector.settings().sharedDataCall()) {
                requireText(external_id, "Indiquez l'identifiant d'un capteur pour faire l'essai.");
            }
            try {
                VendorResponse response = vendor_api.get(
                        connector, connector.settings().dataPath(), blankToNull(external_id), null);
                body = response.body();
                duration = response.durationMs();
            } catch (VendorApiException e) {
                return failure(e.getMessage());
            }
        }
        validateZone(connector.settings().timezone());
        List<ModelMeasure> complete = measures == null ? List.of() : measures.stream()
                .filter(m -> m.type() != null && !isBlank(m.path())
                        && (m.type() != ParameterType.GEOSPATIAL || !isBlank(m.longitudePath())))
                .toList();
        List<Object> records = isBlank(external_id)
                ? VendorPayloadParser.records(connector.settings(), body, null)
                : VendorPayloadParser.recordsOf(connector.settings(), body, external_id.trim());
        List<SensorReading> readings = VendorPayloadParser.readings(connector.settings(), complete, battery_path, records);
        SensorReading latest = readings.isEmpty() ? null : readings.get(readings.size() - 1);
        Map<String, Object> values = new LinkedHashMap<>();
        if (latest != null) {
            complete.forEach(m -> values.put(m.key(), latest.values().get(m.key())));
        }
        return new TestReport(true, null, duration, shown(body),
                JsonPathReader.leaves(records.isEmpty() ? body : records.get(records.size() - 1)),
                JsonPathReader.listPaths(body), List.of(), values,
                latest == null ? null : latest.timestamp(), latest == null ? null : latest.battery(), records.size());
    }

    private DeviceConnector sampleConnector(ConnectorDraft draft) {
        // Nothing is called: the address and the credentials do not matter.
        return build(new ConnectorDraft(draft.name(), draft.mode(), null, draft.settings(), ConnectorAuth.none(),
                null, true), null);
    }

    private static TestReport failure(String message) {
        return new TestReport(false, message, null, null, Map.of(), List.of(), List.of(), Map.of(), null, null, 0);
    }

    private String shown(Object body) {
        try {
            String text = json.writerWithDefaultPrettyPrinter().writeValueAsString(body);
            return text.length() <= MAX_SHOWN_CHARS ? text : text.substring(0, MAX_SHOWN_CHARS) + "\n…";
        } catch (JsonProcessingException e) {
            return String.valueOf(body);
        }
    }

    // ------------------------------------------------------------------ models

    public record ModelDraft(
            UUID connectorId, String name, String manufacturer, List<ModelMeasure> measures, String batteryPath
    ) {
    }

    public List<DeviceModel> listModels() {
        return persistence.findModels();
    }

    public DeviceModel createModel(ModelDraft draft) {
        Instant now = Instant.now();
        DeviceModel model = checked(UUID.randomUUID(), draft, now, now);
        persistence.insertModel(model);
        return model;
    }

    public DeviceModel updateModel(UUID id, ModelDraft draft) {
        DeviceModel stored = requireModel(id);
        DeviceModel model = checked(id, draft, stored.createdAt(), Instant.now());
        if (!model.connectorId().equals(stored.connectorId()) && persistence.countDevicesByModel(id) > 0) {
            throw DeviceManagerException.conflict("MODEL_IN_USE",
                    "Des capteurs utilisent ce modèle : son connecteur ne peut plus changer.");
        }
        persistence.updateModel(model);
        return model;
    }

    public void deleteModel(UUID id) {
        requireModel(id);
        if (persistence.countDevicesByModel(id) > 0) {
            throw DeviceManagerException.conflict("MODEL_IN_USE",
                    "Des capteurs utilisent ce modèle. Supprimez-les d'abord.");
        }
        persistence.deleteModel(id);
    }

    public DeviceModel requireModel(UUID id) {
        return persistence.findModel(id).orElseThrow(() ->
                DeviceManagerException.notFound("MODEL_NOT_FOUND", "Modèle introuvable."));
    }

    private DeviceModel checked(UUID id, ModelDraft draft, Instant created_at, Instant updated_at) {
        requireText(draft.name(), "Le nom du modèle est requis.");
        if (draft.connectorId() == null) {
            throw new IllegalArgumentException("Choisissez le connecteur utilisé par ce modèle.");
        }
        requireConnector(draft.connectorId());
        List<ModelMeasure> measures = draft.measures() == null ? List.of() : draft.measures();
        if (measures.isEmpty() || measures.size() > MAX_MEASURES) {
            throw new IllegalArgumentException("Un modèle comporte entre 1 et 30 mesures.");
        }
        Set<String> names = new HashSet<>();
        Set<String> keys = new HashSet<>();
        List<ModelMeasure> clean = new ArrayList<>();
        for (ModelMeasure m : measures) {
            requireText(m.name(), "Chaque mesure doit avoir un nom.");
            if (m.type() == null || isBlank(m.path()) || (m.type() == ParameterType.GEOSPATIAL && isBlank(m.longitudePath()))) {
                throw new IllegalArgumentException("La mesure '" + m.name().trim() + "' est incomplète.");
            }
            JsonPathReader.validate(m.path());
            JsonPathReader.validate(m.longitudePath());
            if (!names.add(m.name().trim().toLowerCase(java.util.Locale.ROOT))) {
                throw new IllegalArgumentException("Deux mesures portent le nom '" + m.name().trim() + "'.");
            }
            boolean numeric = m.type() == ParameterType.NUMERIC;
            String key = isBlank(m.key()) || !keys.add(m.key()) ? UUID.randomUUID().toString() : m.key();
            clean.add(new ModelMeasure(key, m.name().trim(), m.type(), numeric ? blankToNull(m.unit()) : null,
                    m.path().trim(), m.type() == ParameterType.GEOSPATIAL ? m.longitudePath().trim() : null,
                    numeric ? m.factor() : null, numeric ? m.offset() : null));
        }
        JsonPathReader.validate(draft.batteryPath());
        return new DeviceModel(id, draft.connectorId(), draft.name().trim(), blankToNull(draft.manufacturer()),
                clean, blankToNull(draft.batteryPath()), created_at, updated_at);
    }

    // ------------------------------------------------------------------ devices

    public record ImportItem(String externalId, String label) {
    }

    /** @param ignored identifiers already in stock for that manufacturer */
    public record ImportResult(List<ManagedDevice> added, List<String> ignored) {
    }

    /** Sensors announced by the manufacturer, to pick from. */
    public List<RemoteDevice> listRemoteDevices(UUID connector_id) {
        DeviceConnector connector = requireConnector(connector_id);
        if (connector.mode() == DeviceConnector.Mode.PUSH || isBlank(connector.settings().devicesPath())) {
            throw new IllegalArgumentException(
                    "Ce connecteur ne fournit pas la liste des capteurs : saisissez leurs identifiants.");
        }
        try {
            Object body = vendor_api.get(connector, connector.settings().devicesPath(), null, null).body();
            return remoteDevices(connector, body, persistence.findExternalIds(connector_id));
        } catch (VendorApiException e) {
            throw new IllegalArgumentException(e.getMessage());
        }
    }

    private static List<RemoteDevice> remoteDevices(DeviceConnector connector, Object body, Set<String> known) {
        ConnectorSettings s = connector.settings();
        if (isBlank(s.devicesIdPath())) {
            return List.of();
        }
        List<RemoteDevice> devices = new ArrayList<>();
        for (Object item : JsonPathReader.readList(body, s.devicesRecordsPath())) {
            Object id = JsonPathReader.read(item, s.devicesIdPath());
            if (id == null || id instanceof Map || id instanceof List) {
                continue;
            }
            Object name = isBlank(s.devicesNamePath()) ? null : JsonPathReader.read(item, s.devicesNamePath());
            devices.add(new RemoteDevice(String.valueOf(id), name == null ? null : String.valueOf(name),
                    known.contains(String.valueOf(id))));
        }
        return devices;
    }

    public ImportResult importDevices(UUID model_id, List<ImportItem> items) {
        DeviceModel model = requireModel(model_id);
        if (items == null || items.isEmpty() || items.size() > MAX_IMPORT) {
            throw new IllegalArgumentException("Importez entre 1 et 1000 capteurs à la fois.");
        }
        Set<String> known = persistence.findExternalIds(model.connectorId());
        List<ManagedDevice> added = new ArrayList<>();
        List<String> ignored = new ArrayList<>();
        for (ImportItem item : items) {
            String external_id = item.externalId() == null ? "" : item.externalId().trim();
            if (external_id.isEmpty() || external_id.length() > 190 || external_id.contains("'")) {
                throw new IllegalArgumentException("Identifiant de capteur invalide : '" + external_id + "'.");
            }
        }
        for (ImportItem item : items) {
            String external_id = item.externalId().trim();
            if (!known.add(external_id)) {
                ignored.add(external_id);
                continue;
            }
            String label = blankToNull(item.label());
            ManagedDevice device = new ManagedDevice(UUID.randomUUID(), model_id, external_id,
                    label == null || label.length() <= 190 ? label : label.substring(0, 190),
                    DeviceActivationService.newCode(), true, null, Map.of(), null, null, null, null, null, Instant.now());
            persistence.insertDevice(device);
            added.add(device);
        }
        return new ImportResult(added, ignored);
    }

    public List<ManagedDeviceView> searchDevices(DeviceFilter filter, int limit, int offset) {
        return persistence.searchDevices(filter, limit, offset);
    }

    public long countDevices(DeviceFilter filter) {
        return persistence.countDevices(filter);
    }

    public void updateDevice(UUID id, String label, Boolean enabled) {
        ManagedDevice device = requireDevice(id);
        persistence.updateDevice(id, label == null ? device.label() : blankToNull(label),
                enabled == null ? device.enabled() : enabled);
    }

    public void releaseDevice(UUID id) {
        requireDevice(id);
        persistence.releaseDevice(id, Instant.now());
    }

    public void deleteDevice(UUID id) {
        if (requireDevice(id).objectId() != null) {
            throw DeviceManagerException.conflict("SENSOR_ALREADY_LINKED",
                    "Ce capteur est utilisé par un client. Libérez-le avant de le supprimer.");
        }
        persistence.deleteDevice(id);
    }

    private ManagedDevice requireDevice(UUID id) {
        return persistence.findDevice(id).orElseThrow(() ->
                DeviceManagerException.notFound("SENSOR_NOT_FOUND", "Capteur introuvable."));
    }

    // ------------------------------------------------------------------ demonstration

    /** Installs the fake manufacturer once: connector, model and three sensors. */
    public DeviceConnector installDemo() {
        DeviceConnector existing = persistence.findConnectors().stream()
                .filter(c -> DEMO_URL.equals(c.baseUrl())).findFirst().orElse(null);
        if (existing != null) {
            return existing;
        }
        DeviceConnector connector = createConnector(new ConnectorDraft(
                "Fabricant de démonstration", DeviceConnector.Mode.PULL, DEMO_URL,
                new ConnectorSettings("/devices", "devices", "id", "name",
                        "/devices/{id}/readings", "readings", null, "time", "UTC"),
                ConnectorAuth.none(), 60, true));
        DeviceModel model = createModel(new ModelDraft(connector.id(), "Sonde de démonstration", "Démonstration", List.of(
                new ModelMeasure(null, "Température", ParameterType.NUMERIC, "°C", "temperature", null, null, null),
                new ModelMeasure(null, "Humidité", ParameterType.NUMERIC, "%", "humidity", null, null, null)
        ), "battery"));
        importDevices(model.id(), listRemoteDevices(connector.id()).stream()
                .map(d -> new ImportItem(d.externalId(), d.name())).toList());
        return connector;
    }

    // ------------------------------------------------------------------ helpers

    private static void validateZone(String timezone) {
        if (!isBlank(timezone)) {
            try {
                ZoneId.of(timezone.trim());
            } catch (DateTimeException e) {
                throw new IllegalArgumentException("Fuseau horaire inconnu : '" + timezone + "'.");
            }
        }
    }

    private static String host(String url) {
        try {
            URI uri = URI.create(url);
            return uri.getScheme() + "://" + uri.getAuthority();
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void requireText(String value, String message) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(message);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
