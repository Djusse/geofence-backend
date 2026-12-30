package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AlerteResumeRapportV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LigneExportMesureV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlageDateV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RapportGenereV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.SerieRapportV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesResumeRapportV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Generates on-demand reports for {@code POST /v1/rapports/generer}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1RapportService {

    private static final int MAX_POINTS_PAR_SERIE = 1000;
    private static final Set<String> PORTEES_VALIDES = Set.of("objet", "utilisateur", "plateforme", "global");

    private final V1ExportService v1_export_service;
    private final V1PlatformContextService v1_platform_context_service;
    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ParameterPersistencePort parameter_persistence_port;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;
    private final ManageAlertsUseCase manage_alerts_use_case;

    public V1RapportService(
            V1ExportService v1_export_service,
            V1PlatformContextService v1_platform_context_service,
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ParameterPersistencePort parameter_persistence_port,
            ParameterMeasurementPersistencePort measurement_persistence_port,
            ManageAlertsUseCase manage_alerts_use_case
    ) {
        this.v1_export_service = v1_export_service;
        this.v1_platform_context_service = v1_platform_context_service;
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.parameter_persistence_port = parameter_persistence_port;
        this.measurement_persistence_port = measurement_persistence_port;
        this.manage_alerts_use_case = manage_alerts_use_case;
    }

    public RapportGenereV1 generer(
            UUID user_id,
            UserRole role,
            UUID jwt_platform_id,
            Map<String, Object> body
    ) {
        String portee = V1RequestParsing.stringOrNull(body, "portee");
        if (portee == null || portee.isBlank()) {
            throw new IllegalArgumentException("portee est requis.");
        }
        validatePortee(portee, role);

        PlageDateV1 plage = V1RequestParsing.parsePlageDate(body, "plageDate");
        List<UUID> parametre_ids = V1RequestParsing.parseUuidList(body.get("parametreIds"), "parametreIds");
        List<UUID> objet_ids = V1RequestParsing.parseUuidList(body.get("objetIds"), "objetIds");
        boolean inclure_statistiques = V1RequestParsing.boolOrDefault(body, "inclureStatistiques", true);
        boolean inclure_series = V1RequestParsing.boolOrDefault(body, "inclureSeries", true);
        boolean inclure_alertes = V1RequestParsing.boolOrDefault(body, "inclureAlertes", true);

        List<UUID> platform_ids = v1_export_service.resolvePlatformIdsForPortee(
                user_id, role, jwt_platform_id, portee
        );
        List<LigneExportMesureV1> mesures = v1_export_service.collectMesures(
                user_id, role, jwt_platform_id, portee, parametre_ids, objet_ids, plage, true
        );

        int objets_concernes = countObjectsInScope(platform_ids, objet_ids);

        AlertFilter alert_filter = buildAlertFilter(portee, platform_ids, user_id, role, plage);

        StatistiquesResumeRapportV1 statistiques = inclure_statistiques
                ? buildStatistiques(mesures, objets_concernes, alert_filter, platform_ids, portee, inclure_alertes)
                : emptyStats();

        List<SerieRapportV1> series = inclure_series
                ? buildSeries(platform_ids, parametre_ids, objet_ids, plage)
                : null;

        List<AlerteResumeRapportV1> alertes_resume = inclure_alertes
                ? buildAlertesResume(alert_filter, platform_ids, portee)
                : null;

        String titre = V1RequestParsing.stringOrNull(body, "titre");
        if (titre == null || titre.isBlank()) {
            titre = "Rapport " + portee + " — " + plage.debut();
        }

        return new RapportGenereV1(
                UUID.randomUUID(),
                titre,
                portee,
                plage,
                Instant.now(),
                statistiques,
                series,
                alertes_resume
        );
    }

    private static void validatePortee(String portee, UserRole role) {
        if (!PORTEES_VALIDES.contains(portee)) {
            throw new IllegalArgumentException("portee invalide: " + portee);
        }
        if ("global".equals(portee) && role != UserRole.SUPER_ADMIN) {
            throw new IllegalArgumentException("Portée globale réservée au super administrateur.");
        }
        if (role == UserRole.SUPER_ADMIN && !Set.of("global", "plateforme").contains(portee)) {
            throw new IllegalArgumentException("Portée non autorisée pour le super administrateur.");
        }
        // Un DEVELOPER (AdminPlateforme) ne supervise pas des objets ou utilisateurs
        // individuels — il configure des templates et reçoit des webhooks.
        // Seule la portée "plateforme" lui est autorisée.
        if (role == UserRole.DEVELOPER && !"plateforme".equals(portee)) {
            throw new IllegalArgumentException(
                    "Portée \"" + portee + "\" non autorisée pour un administrateur de plateforme. "
                    + "Utilisez la portée \"plateforme\"."
            );
        }
    }

    private int countObjectsInScope(List<UUID> platform_ids, List<UUID> objet_ids) {
        Set<UUID> object_ids = new HashSet<>();
        for (UUID platform_id : platform_ids) {
            for (PlatformObject object : manage_platform_object_use_case.listObjects(platform_id)) {
                if (!objet_ids.isEmpty() && !objet_ids.contains(object.id())) {
                    continue;
                }
                object_ids.add(object.id());
            }
        }
        return object_ids.size();
    }

    private AlertFilter buildAlertFilter(
            String portee,
            List<UUID> platform_ids,
            UUID user_id,
            UserRole role,
            PlageDateV1 plage
    ) {
        UUID platform_id = switch (portee) {
            case "global" -> null;
            case "plateforme" -> platform_ids.size() == 1 ? platform_ids.get(0) : null;
            default -> v1_platform_context_service.resolvePlatformId(user_id, role, platform_ids.isEmpty() ? null : platform_ids.get(0));
        };
        // owner_user_id ne s'applique qu'aux portées "utilisateur" / "objet" pour les INDIVIDUAL.
        // Un DEVELOPER ne filtre jamais par propriétaire utilisateur — ses alertes sont
        // scopées à la plateforme uniquement.
        UUID owner_user_id = ("utilisateur".equals(portee) || "objet".equals(portee))
                && role == UserRole.INDIVIDUAL ? user_id : null;
        UserRole owner_type = owner_user_id != null ? role : null;
        return new AlertFilter(
                platform_id,
                owner_user_id,
                owner_type,
                null,
                null,
                null,
                null,
                null,
                null,
                plage.debut(),
                plage.fin()
        );
    }

    private StatistiquesResumeRapportV1 buildStatistiques(
            List<LigneExportMesureV1> mesures,
            int objets_concernes,
            AlertFilter alert_filter,
            List<UUID> platform_ids,
            String portee,
            boolean inclure_alertes
    ) {
        DoubleSummaryStatistics stats = mesures.stream()
                .map(LigneExportMesureV1::valeur)
                .map(V1RapportService::tryParseDouble)
                .filter(value -> value != null)
                .mapToDouble(Double::doubleValue)
                .summaryStatistics();
        long alertes = inclure_alertes ? countAlerts(alert_filter, platform_ids, portee) : 0;
        return new StatistiquesResumeRapportV1(
                mesures.size(),
                alertes,
                objets_concernes,
                stats.getCount() == 0 ? null : stats.getAverage(),
                stats.getCount() == 0 ? null : stats.getMin(),
                stats.getCount() == 0 ? null : stats.getMax()
        );
    }

    private long countAlerts(AlertFilter alert_filter, List<UUID> platform_ids, String portee) {
        if ("plateforme".equals(portee) && platform_ids.size() > 1) {
            return platform_ids.stream()
                    .mapToLong(platform_id -> manage_alerts_use_case.summary(
                            withPlatform(alert_filter, platform_id)
                    ).total())
                    .sum();
        }
        return manage_alerts_use_case.summary(alert_filter).total();
    }

    private static AlertFilter withPlatform(AlertFilter filter, UUID platform_id) {
        return new AlertFilter(
                platform_id,
                filter.ownerUserId(),
                filter.ownerType(),
                filter.objectId(),
                filter.parameterId(),
                filter.status(),
                filter.ruleType(),
                filter.severity(),
                filter.channel(),
                filter.from(),
                filter.to()
        );
    }

    private static Double tryParseDouble(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static StatistiquesResumeRapportV1 emptyStats() {
        return new StatistiquesResumeRapportV1(0, 0, 0, null, null, null);
    }

    private List<SerieRapportV1> buildSeries(
            List<UUID> platform_ids,
            List<UUID> parametre_ids,
            List<UUID> objet_ids,
            PlageDateV1 plage
    ) {
        List<SerieRapportV1> series = new ArrayList<>();
        List<ObjectParameter> parameters = resolveParameters(platform_ids, parametre_ids, objet_ids);
        for (ObjectParameter parameter : parameters) {
            if (parameter.parameter_type() != ParameterType.NUMERIC) {
                continue;
            }
            List<SerieRapportV1.PointSerieRapportV1> points = measurement_persistence_port
                    .findSampledBetween(parameter.id(), plage.debut(), plage.fin(), MAX_POINTS_PAR_SERIE).stream()
                    .filter(measurement -> measurement.numericValue() != null)
                    .map(measurement -> new SerieRapportV1.PointSerieRapportV1(
                            measurement.recordedAt(),
                            measurement.numericValue().doubleValue()
                    ))
                    .toList();
            if (!points.isEmpty()) {
                series.add(new SerieRapportV1(
                        parameter.id().toString(),
                        parameter.name(),
                        null,
                        points
                ));
            }
        }
        return series;
    }

    private List<ObjectParameter> resolveParameters(
            List<UUID> platform_ids,
            List<UUID> parametre_ids,
            List<UUID> objet_ids
    ) {
        if (!parametre_ids.isEmpty()) {
            return parametre_ids.stream()
                    .map(id -> parameter_persistence_port.findById(id).orElseThrow())
                    .toList();
        }
        List<ObjectParameter> parameters = new ArrayList<>();
        for (UUID platform_id : platform_ids) {
            for (PlatformObject object : manage_platform_object_use_case.listObjects(platform_id)) {
                if (!objet_ids.isEmpty() && !objet_ids.contains(object.id())) {
                    continue;
                }
                parameters.addAll(parameter_persistence_port.findAllByObjectId(object.id()));
            }
        }
        return parameters;
    }

    private List<AlerteResumeRapportV1> buildAlertesResume(
            AlertFilter filter,
            List<UUID> platform_ids,
            String portee
    ) {
        Map<String, Long> counts = new LinkedHashMap<>();
        if ("plateforme".equals(portee) && platform_ids.size() > 1) {
            for (UUID platform_id : platform_ids) {
                mergeAlertCounts(counts, manage_alerts_use_case.list(withPlatform(filter, platform_id), 0, 10_000));
            }
        } else {
            mergeAlertCounts(counts, manage_alerts_use_case.list(filter, 0, 10_000));
        }
        return counts.entrySet().stream()
                .map(entry -> new AlerteResumeRapportV1(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static void mergeAlertCounts(Map<String, Long> counts, List<Alert> alerts) {
        for (Alert alert : alerts) {
            String severite = V1Mapper.toSeveriteV1(alert.severity());
            counts.merge(severite, 1L, Long::sum);
        }
    }
}
