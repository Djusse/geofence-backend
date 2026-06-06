package com.yowyob.geofence.application.service;

import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RapportPlanifieV1;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory scheduled report store scoped per user.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class V1ScheduledReportService {

    private final Map<UUID, List<RapportPlanifieV1>> reports_by_user = new ConcurrentHashMap<>();

    public List<RapportPlanifieV1> listByUser(UUID user_id) {
        return List.copyOf(reports_by_user.getOrDefault(user_id, List.of()));
    }

    public RapportPlanifieV1 create(UUID user_id, Map<String, Object> body) {
        RapportPlanifieV1 report = new RapportPlanifieV1(
                UUID.randomUUID(),
                requireField(body, "titre"),
                requireField(body, "portee"),
                requireField(body, "frequence"),
                requireField(body, "format"),
                requireField(body, "emailDestinataire"),
                true,
                computeNextSendAt(requireField(body, "frequence")),
                Instant.now()
        );
        reports_by_user.compute(user_id, (id, existing) -> {
            List<RapportPlanifieV1> updated = new ArrayList<>(existing == null ? List.of() : existing);
            updated.add(report);
            return updated;
        });
        return report;
    }

    public RapportPlanifieV1 update(UUID user_id, UUID report_id, Map<String, Object> body) {
        List<RapportPlanifieV1> reports = new ArrayList<>(listByUser(user_id));
        for (int index = 0; index < reports.size(); index++) {
            RapportPlanifieV1 current = reports.get(index);
            if (!current.id().equals(report_id)) {
                continue;
            }
            RapportPlanifieV1 updated = new RapportPlanifieV1(
                    current.id(),
                    body.containsKey("titre") ? String.valueOf(body.get("titre")) : current.titre(),
                    body.containsKey("portee") ? String.valueOf(body.get("portee")) : current.portee(),
                    body.containsKey("frequence") ? String.valueOf(body.get("frequence")) : current.frequence(),
                    body.containsKey("format") ? String.valueOf(body.get("format")) : current.format(),
                    body.containsKey("emailDestinataire")
                            ? String.valueOf(body.get("emailDestinataire"))
                            : current.emailDestinataire(),
                    body.containsKey("estActif") ? (Boolean) body.get("estActif") : current.estActif(),
                    current.prochainEnvoiAt(),
                    current.createdAt()
            );
            reports.set(index, updated);
            reports_by_user.put(user_id, List.copyOf(reports));
            return updated;
        }
        throw new IllegalArgumentException("Rapport planifié introuvable: " + report_id);
    }

    public void delete(UUID user_id, UUID report_id) {
        List<RapportPlanifieV1> remaining = listByUser(user_id).stream()
                .filter(report -> !report.id().equals(report_id))
                .toList();
        if (remaining.size() == listByUser(user_id).size()) {
            throw new IllegalArgumentException("Rapport planifié introuvable: " + report_id);
        }
        reports_by_user.put(user_id, remaining);
    }

    private static String requireField(Map<String, Object> body, String field) {
        Object value = body.get(field);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(field + " est requis.");
        }
        return String.valueOf(value).trim();
    }

    private static Instant computeNextSendAt(String frequence) {
        Instant now = Instant.now();
        return switch (frequence) {
            case "quotidien" -> now.plus(1, ChronoUnit.DAYS);
            case "mensuel" -> now.plus(30, ChronoUnit.DAYS);
            default -> now.plus(7, ChronoUnit.DAYS);
        };
    }
}
