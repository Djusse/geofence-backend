package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.devicemanager.DeviceActivationService;
import com.yowyob.geofence.application.service.devicemanager.DeviceCatalogService;
import com.yowyob.geofence.application.service.devicemanager.DeviceCatalogService.ConnectorDraft;
import com.yowyob.geofence.application.service.devicemanager.DeviceCatalogService.ModelDraft;
import com.yowyob.geofence.application.service.devicemanager.DeviceCatalogService.TestReport;
import com.yowyob.geofence.application.service.devicemanager.DeviceCollectService;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorAuth;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorSettings;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.DeviceModel;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDevice;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDeviceView;
import com.yowyob.geofence.domain.model.devicemanager.ModelMeasure;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.AppareilDistant;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.Authentification;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.Capteur;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.Champ;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.Connecteur;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.DemandeEssai;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.DemandeImport;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.Mesure;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.Modele;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.ModificationCapteur;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.Reglages;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.ResultatEssai;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.ResultatImport;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponsePaginee;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.RequestLanguage;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1RoleSupport;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Sensor manager of the superAdmin: connectors, models and sensors in stock. */
@RestController
@RequestMapping("/v1/admin/capteurs")
public class V1GestionCapteursController {

    private final DeviceCatalogService catalog;
    private final DeviceCollectService collect_service;
    private final DeviceManagerPersistencePort persistence;

    public V1GestionCapteursController(
            DeviceCatalogService catalog,
            DeviceCollectService collect_service,
            DeviceManagerPersistencePort persistence
    ) {
        this.catalog = catalog;
        this.collect_service = collect_service;
        this.persistence = persistence;
    }

    // ------------------------------------------------------------------ connectors

    @GetMapping("/connecteurs")
    public Mono<List<Connecteur>> listConnectors(ServerWebExchange exchange) {
        return admin(exchange, () -> catalog.listConnectors().stream().map(c -> toConnecteur(c, exchange)).toList());
    }

    @PostMapping("/connecteurs")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Connecteur> createConnector(ServerWebExchange exchange, @RequestBody Connecteur body) {
        return admin(exchange, () -> toConnecteur(catalog.createConnector(toDraft(body)), exchange));
    }

    @PutMapping("/connecteurs/{id}")
    public Mono<Connecteur> updateConnector(ServerWebExchange exchange, @PathVariable UUID id, @RequestBody Connecteur body) {
        return admin(exchange, () -> toConnecteur(catalog.updateConnector(id, toDraft(body)), exchange));
    }

    @DeleteMapping("/connecteurs/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteConnector(ServerWebExchange exchange, @PathVariable UUID id) {
        return adminRun(exchange, () -> catalog.deleteConnector(id));
    }

    /** Tries an unsaved connector (and measures) and returns what the manufacturer answered. */
    @PostMapping("/connecteurs/essai")
    public Mono<ResultatEssai> test(ServerWebExchange exchange, @RequestBody DemandeEssai body) {
        return admin(exchange, () -> {
            if (body.connecteur() == null) {
                throw new IllegalArgumentException("Le connecteur à essayer est requis.");
            }
            ConnectorDraft draft = toDraft(body.connecteur());
            TestReport report = "liste".equals(body.cible())
                    ? catalog.testDevices(draft, body.connecteurId())
                    : catalog.testData(draft, body.connecteurId(), body.identifiant(), body.exemple(),
                            toMeasures(body.mesures()), body.cheminBatterie());
            return new ResultatEssai(report.ok(), RequestLanguage.translate(exchange, report.error()), report.durationMs(),
                    report.response(),
                    report.fields().entrySet().stream().map(e -> new Champ(e.getKey(), e.getValue())).toList(),
                    report.lists(),
                    report.devices().stream().map(d -> new AppareilDistant(d.externalId(), d.name(), d.known())).toList(),
                    report.measures(), report.measuredAt(), report.battery(), report.records());
        });
    }

    /** Reads the linked sensors now instead of waiting for the next cycle. */
    @PostMapping("/connecteurs/{id}/lecture")
    public Mono<Connecteur> readNow(ServerWebExchange exchange, @PathVariable UUID id) {
        return admin(exchange, () -> {
            catalog.requireConnector(id);
            collect_service.collect(id);
            return toConnecteur(catalog.requireConnector(id), exchange);
        });
    }

    @PostMapping("/connecteurs/{id}/renouveler-reception")
    public Mono<Connecteur> renewReception(ServerWebExchange exchange, @PathVariable UUID id) {
        return admin(exchange, () -> toConnecteur(catalog.renewReceptionToken(id), exchange));
    }

    @GetMapping("/connecteurs/{id}/capteurs-distants")
    public Mono<List<AppareilDistant>> listRemote(ServerWebExchange exchange, @PathVariable UUID id) {
        return admin(exchange, () -> catalog.listRemoteDevices(id).stream()
                .map(d -> new AppareilDistant(d.externalId(), d.name(), d.known())).toList());
    }

    /** Installs the built-in fake manufacturer, to try the whole procedure. */
    @PostMapping("/demonstration")
    public Mono<Connecteur> installDemo(ServerWebExchange exchange) {
        return admin(exchange, () -> toConnecteur(catalog.installDemo(), exchange));
    }

    // ------------------------------------------------------------------ models

    @GetMapping("/modeles")
    public Mono<List<Modele>> listModels(ServerWebExchange exchange) {
        return admin(exchange, () -> catalog.listModels().stream().map(this::toModele).toList());
    }

    @PostMapping("/modeles")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Modele> createModel(ServerWebExchange exchange, @RequestBody Modele body) {
        return admin(exchange, () -> toModele(catalog.createModel(toDraft(body))));
    }

    @PutMapping("/modeles/{id}")
    public Mono<Modele> updateModel(ServerWebExchange exchange, @PathVariable UUID id, @RequestBody Modele body) {
        return admin(exchange, () -> toModele(catalog.updateModel(id, toDraft(body))));
    }

    @DeleteMapping("/modeles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteModel(ServerWebExchange exchange, @PathVariable UUID id) {
        return adminRun(exchange, () -> catalog.deleteModel(id));
    }

    // ------------------------------------------------------------------ sensors

    @GetMapping
    public Mono<ReponsePaginee<Capteur>> listSensors(
            ServerWebExchange exchange,
            @RequestParam(required = false) UUID modele,
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String recherche,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limite
    ) {
        return admin(exchange, () -> {
            var filter = new DeviceManagerPersistencePort.DeviceFilter(modele, statut, recherche);
            int size = Math.clamp(limite, 1, 1000);
            int current = Math.max(1, page);
            long total = catalog.countDevices(filter);
            int pages = (int) ((total + size - 1) / size);
            List<Capteur> items = catalog.searchDevices(filter, size, (current - 1) * size).stream()
                    .map(view -> toCapteur(view, exchange)).toList();
            return new ReponsePaginee<>(items, total, current, size, pages, current < pages, current > 1 && pages > 0);
        });
    }

    @PostMapping("/import")
    public Mono<ResultatImport> importSensors(ServerWebExchange exchange, @RequestBody DemandeImport body) {
        return admin(exchange, () -> {
            var result = catalog.importDevices(body.modeleId(), body.capteurs() == null ? List.of() : body.capteurs().stream()
                    .map(c -> new DeviceCatalogService.ImportItem(c.identifiant(), c.nom())).toList());
            return new ResultatImport(result.added().size(), result.ignored());
        });
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> updateSensor(ServerWebExchange exchange, @PathVariable UUID id, @RequestBody ModificationCapteur body) {
        return adminRun(exchange, () -> catalog.updateDevice(id, body.nom(), body.actif()));
    }

    /** Detaches the sensor from the customer's object; its code can be used again. */
    @PostMapping("/{id}/liberer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> releaseSensor(ServerWebExchange exchange, @PathVariable UUID id) {
        return adminRun(exchange, () -> catalog.releaseDevice(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteSensor(ServerWebExchange exchange, @PathVariable UUID id) {
        return adminRun(exchange, () -> catalog.deleteDevice(id));
    }

    // ------------------------------------------------------------------ helpers

    private static <T> Mono<T> admin(ServerWebExchange exchange, Supplier<T> action) {
        V1RoleSupport.requireSuperAdmin(V1AuthenticationWebFilter.requireAuthentication(exchange));
        return Mono.fromSupplier(action).subscribeOn(Schedulers.boundedElastic());
    }

    private static Mono<Void> adminRun(ServerWebExchange exchange, Runnable action) {
        V1RoleSupport.requireSuperAdmin(V1AuthenticationWebFilter.requireAuthentication(exchange));
        return Mono.<Void>fromRunnable(action).subscribeOn(Schedulers.boundedElastic());
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Valeur inconnue : '" + value + "'.");
        }
    }

    private static ConnectorDraft toDraft(Connecteur body) {
        Authentification a = body.authentification();
        Reglages r = body.reglages();
        return new ConnectorDraft(body.nom(), parse(DeviceConnector.Mode.class, body.mode(), DeviceConnector.Mode.PULL),
                body.urlBase(),
                r == null ? null : new ConnectorSettings(r.adresseListe(), r.cheminListe(), r.cheminIdentifiant(),
                        r.cheminNom(), r.adresseMesures(), r.cheminReleves(), r.cheminCapteurReleve(), r.cheminDate(), r.fuseau()),
                a == null ? null : new ConnectorAuth(parse(ConnectorAuth.Type.class, a.type(), ConnectorAuth.Type.NONE),
                        a.nom() == null ? null : a.nom().trim(), a.secret() == null ? null : a.secret().trim(),
                        a.cheminConnexion(), a.champIdentifiant(), a.champSecret(), a.cheminJeton(),
                        a.enTeteJeton() == null ? null : a.enTeteJeton().trim()),
                body.intervalleSecondes(), body.actif());
    }

    private static Connecteur toConnecteur(DeviceConnector c, ServerWebExchange exchange) {
        ConnectorSettings s = c.settings();
        // Unreadable credentials are shown as missing: they have to be typed again.
        ConnectorAuth a = c.auth() == null ? ConnectorAuth.none() : c.auth();
        return new Connecteur(c.id(), c.name(), c.mode().name(), c.baseUrl(),
                new Reglages(s.devicesPath(), s.devicesRecordsPath(), s.devicesIdPath(), s.devicesNamePath(), s.dataPath(),
                        s.recordsPath(), s.recordDeviceIdPath(), s.timestampPath(), s.timezone()),
                new Authentification(a.type().name(), a.name(), null, a.secret() != null, a.loginPath(), a.loginUserField(),
                        a.loginSecretField(), a.tokenPath(), a.tokenHeader()),
                c.pollIntervalSeconds(), c.active(), "/v1/capteurs/reception/" + c.receptionToken(),
                c.lastSyncAt(), RequestLanguage.translate(exchange, c.lastError()), c.createdAt());
    }

    private static ModelDraft toDraft(Modele body) {
        return new ModelDraft(body.connecteurId(), body.nom(), body.fabricant(), toMeasures(body.mesures()), body.cheminBatterie());
    }

    private static List<ModelMeasure> toMeasures(List<Mesure> measures) {
        return measures == null ? List.of() : measures.stream().map(m -> new ModelMeasure(
                m.cle(), m.nom(), parse(ParameterType.class, m.type(), null), m.unite(), m.chemin(), m.cheminLongitude(),
                m.facteur(), m.decalage())).toList();
    }

    private Modele toModele(DeviceModel m) {
        return new Modele(m.id(), m.connectorId(), m.name(), m.manufacturer(),
                m.measures().stream().map(x -> new Mesure(x.key(), x.name(), x.type().name(), x.unit(), x.path(),
                        x.longitudePath(), x.factor(), x.offset())).toList(),
                m.batteryPath(), persistence.countDevicesByModel(m.id()));
    }

    private static Capteur toCapteur(ManagedDeviceView view, ServerWebExchange exchange) {
        ManagedDevice d = view.device();
        return new Capteur(d.id(), d.modelId(), view.modelName(), view.connectorName(), d.externalId(), d.label(),
                d.activationCode(),
                d.status(Instant.now(), DeviceActivationService.silentAfterSeconds(view.pollIntervalSeconds())),
                d.enabled(), view.objectName(), view.platformName(), d.activatedAt(), d.lastContactAt(), d.battery(),
                RequestLanguage.translate(exchange, d.lastError()));
    }
}
