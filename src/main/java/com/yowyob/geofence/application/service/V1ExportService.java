package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LigneExportMesureV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlageDateV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ResultatExportV1;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Builds measurement export payloads for {@code POST /v1/export/mesures}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1ExportService {

    private static final int DEFAULT_LIMIT = 10_000;

    private final V1PlatformContextService v1_platform_context_service;
    private final PlatformPersistencePort platform_persistence_port;
    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ParameterPersistencePort parameter_persistence_port;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;

    public V1ExportService(
            V1PlatformContextService v1_platform_context_service,
            PlatformPersistencePort platform_persistence_port,
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ParameterPersistencePort parameter_persistence_port,
            ParameterMeasurementPersistencePort measurement_persistence_port
    ) {
        this.v1_platform_context_service = v1_platform_context_service;
        this.platform_persistence_port = platform_persistence_port;
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.parameter_persistence_port = parameter_persistence_port;
        this.measurement_persistence_port = measurement_persistence_port;
    }

    public ResultatExportV1 exportMesures(
            UUID user_id,
            UserRole role,
            UUID jwt_platform_id,
            Map<String, Object> body
    ) {
        List<UUID> parametre_ids = V1RequestParsing.parseUuidList(body.get("parametreIds"), "parametreIds");
        if (parametre_ids.isEmpty()) {
            throw new IllegalArgumentException("parametreIds est requis.");
        }
        PlageDateV1 plage = V1RequestParsing.parsePlageDate(body, "plageDate");
        List<UUID> objet_ids = V1RequestParsing.parseUuidList(body.get("objetIds"), "objetIds");
        int limite = Math.max(1, V1RequestParsing.intOrDefault(body, "limite", DEFAULT_LIMIT));
        boolean echantillonnage = V1RequestParsing.boolOrDefault(body, "echantillonnage", false);
        boolean inclure_metadonnees = V1RequestParsing.boolOrDefault(body, "inclureMetadonnees", true);

        List<UUID> platform_ids = resolvePlatformIds(user_id, role, jwt_platform_id);
        List<LigneExportMesureV1> lignes = new ArrayList<>();
        for (UUID parametre_id : parametre_ids) {
            ObjectParameter parameter = parameter_persistence_port.findById(parametre_id)
                    .orElseThrow(() -> new IllegalArgumentException("Paramètre introuvable: " + parametre_id));
            PlatformObject object = requireAccessibleObject(platform_ids, parameter.object_id(), objet_ids);
            List<ParameterMeasurement> measurements = measurement_persistence_port.findByParameterIdBetween(
                    parametre_id, plage.debut(), plage.fin()
            );
            for (ParameterMeasurement measurement : measurements) {
                lignes.add(toLigne(measurement, object, parameter, inclure_metadonnees));
            }
        }
        lignes.sort(Comparator.comparing(LigneExportMesureV1::timestamp));
        long total = lignes.size();
        List<LigneExportMesureV1> limited = applyLimit(lignes, limite, echantillonnage);
        return new ResultatExportV1(limited, total, total > limited.size(), limite);
    }

    List<LigneExportMesureV1> collectMesures(
            UUID user_id,
            UserRole role,
            UUID jwt_platform_id,
            String portee,
            List<UUID> parametre_ids,
            List<UUID> objet_ids,
            PlageDateV1 plage,
            boolean inclure_metadonnees
    ) {
        List<UUID> platform_ids = resolvePlatformIdsForPortee(user_id, role, jwt_platform_id, portee);
        List<LigneExportMesureV1> lignes = new ArrayList<>();
        List<UUID> parameter_filter = parametre_ids == null || parametre_ids.isEmpty()
                ? List.of()
                : parametre_ids;
        if (parameter_filter.isEmpty()) {
            for (UUID platform_id : platform_ids) {
                for (PlatformObject object : manage_platform_object_use_case.listObjects(platform_id)) {
                    if (!objet_ids.isEmpty() && !objet_ids.contains(object.id())) {
                        continue;
                    }
                    for (ObjectParameter parameter : parameter_persistence_port.findAllByObjectId(object.id())) {
                        appendMeasurements(lignes, object, parameter, plage, inclure_metadonnees);
                    }
                }
            }
            return lignes;
        }
        for (UUID parametre_id : parameter_filter) {
            ObjectParameter parameter = parameter_persistence_port.findById(parametre_id)
                    .orElseThrow(() -> new IllegalArgumentException("Paramètre introuvable: " + parametre_id));
            PlatformObject object = requireAccessibleObject(platform_ids, parameter.object_id(), objet_ids);
            appendMeasurements(lignes, object, parameter, plage, inclure_metadonnees);
        }
        return lignes;
    }

    private void appendMeasurements(
            List<LigneExportMesureV1> lignes,
            PlatformObject object,
            ObjectParameter parameter,
            PlageDateV1 plage,
            boolean inclure_metadonnees
    ) {
        measurement_persistence_port.findByParameterIdBetween(parameter.id(), plage.debut(), plage.fin()).stream()
                .map(measurement -> toLigne(measurement, object, parameter, inclure_metadonnees))
                .forEach(lignes::add);
    }

    private PlatformObject requireAccessibleObject(
            List<UUID> platform_ids,
            UUID object_id,
            List<UUID> objet_ids_filter
    ) {
        if (!objet_ids_filter.isEmpty() && !objet_ids_filter.contains(object_id)) {
            throw new IllegalArgumentException("Objet hors périmètre: " + object_id);
        }
        for (UUID platform_id : platform_ids) {
            var object = manage_platform_object_use_case.getObject(platform_id, object_id);
            if (object.isPresent()) {
                return object.get();
            }
        }
        throw new IllegalArgumentException("Objet inaccessible: " + object_id);
    }

    List<UUID> resolvePlatformIdsForPortee(
            UUID user_id,
            UserRole role,
            UUID jwt_platform_id,
            String portee
    ) {
        if ("global".equals(portee)) {
            if (role != UserRole.SUPER_ADMIN) {
                throw new IllegalArgumentException("Portée globale réservée au super administrateur.");
            }
            return platform_persistence_port.findAll().stream().map(Platform::id).toList();
        }
        if (role == UserRole.SUPER_ADMIN) {
            if ("plateforme".equals(portee)) {
                return platform_persistence_port.findAll().stream().map(Platform::id).toList();
            }
            throw new IllegalArgumentException("Portée \"" + portee + "\" non autorisée pour le super administrateur.");
        }
        if (role == UserRole.INDIVIDUAL) {
            return List.of(v1_platform_context_service.ensurePersonalPlatform(user_id).id());
        }
        if (role == UserRole.DEVELOPER) {
            // Un DEVELOPER n'a accès qu'à la portée "plateforme".
            // Les portées "utilisateur" et "objet" sont réservées aux INDIVIDUAL.
            if (!"plateforme".equals(portee)) {
                throw new IllegalArgumentException(
                        "Portée \"" + portee + "\" non autorisée pour un administrateur de plateforme. "
                        + "Utilisez la portée \"plateforme\"."
                );
            }
            if (jwt_platform_id != null) {
                return List.of(jwt_platform_id);
            }
            return platform_persistence_port.findAllByDeveloperId(user_id).stream()
                    .map(Platform::id)
                    .toList();
        }
        throw new IllegalArgumentException("Rôle non pris en charge pour les rapports.");
    }

    private List<UUID> resolvePlatformIds(UUID user_id, UserRole role, UUID jwt_platform_id) {
        if (role == UserRole.INDIVIDUAL) {
            return List.of(v1_platform_context_service.ensurePersonalPlatform(user_id).id());
        }
        if (role == UserRole.DEVELOPER) {
            if (jwt_platform_id != null) {
                return List.of(jwt_platform_id);
            }
            return platform_persistence_port.findAllByDeveloperId(user_id).stream()
                    .map(Platform::id)
                    .toList();
        }
        throw new IllegalArgumentException("Les super administrateurs ne peuvent pas exporter de mesures.");
    }

    private static LigneExportMesureV1 toLigne(
            ParameterMeasurement measurement,
            PlatformObject object,
            ObjectParameter parameter,
            boolean inclure_metadonnees
    ) {
        return new LigneExportMesureV1(
                measurement.id().toString(),
                object.id().toString(),
                inclure_metadonnees ? object.name() : null,
                parameter.id().toString(),
                inclure_metadonnees ? parameter.name() : null,
                formatValeur(measurement),
                null,
                "normal",
                measurement.recordedAt(),
                null
        );
    }

    static String formatValeur(ParameterMeasurement measurement) {
        return switch (measurement.parameterType()) {
            case NUMERIC -> measurement.numericValue() == null ? "" : measurement.numericValue().toPlainString();
            case STRING -> measurement.stringValue() == null ? "" : measurement.stringValue();
            case GEOSPATIAL -> measurement.rawJson() == null ? "" : measurement.rawJson();
        };
    }

    static List<LigneExportMesureV1> applyLimit(
            List<LigneExportMesureV1> lignes,
            int limite,
            boolean echantillonnage
    ) {
        if (lignes.size() <= limite) {
            return lignes;
        }
        if (echantillonnage) {
            int pas = (int) Math.ceil((double) lignes.size() / limite);
            List<LigneExportMesureV1> sample = new ArrayList<>();
            for (int index = 0; index < lignes.size() && sample.size() < limite; index += pas) {
                sample.add(lignes.get(index));
            }
            return sample;
        }
        return List.copyOf(lignes.subList(0, limite));
    }

    static Double averageNumeric(List<ParameterMeasurement> measurements) {
        List<BigDecimal> values = measurements.stream()
                .filter(measurement -> measurement.parameterType() == ParameterType.NUMERIC)
                .map(ParameterMeasurement::numericValue)
                .filter(value -> value != null)
                .toList();
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 4, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    static Double minNumeric(List<ParameterMeasurement> measurements) {
        return measurements.stream()
                .filter(measurement -> measurement.parameterType() == ParameterType.NUMERIC)
                .map(ParameterMeasurement::numericValue)
                .filter(value -> value != null)
                .map(BigDecimal::doubleValue)
                .min(Double::compareTo)
                .orElse(null);
    }

    static Double maxNumeric(List<ParameterMeasurement> measurements) {
        return measurements.stream()
                .filter(measurement -> measurement.parameterType() == ParameterType.NUMERIC)
                .map(ParameterMeasurement::numericValue)
                .filter(value -> value != null)
                .map(BigDecimal::doubleValue)
                .max(Double::compareTo)
                .orElse(null);
    }
}
