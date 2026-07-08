package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * On-demand generated report payload.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record RapportGenereV1(
        UUID id,
        String titre,
        String portee,
        PlageDateV1 plageDate,
        Instant genereLe,
        StatistiquesResumeRapportV1 statistiques,
        List<SerieRapportV1> series,
        List<AlerteResumeRapportV1> alertesResume
) {
}
