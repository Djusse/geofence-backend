package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Scheduled report configuration for a user.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record RapportPlanifieV1(
        UUID id,
        String titre,
        String portee,
        String frequence,
        String format,
        String emailDestinataire,
        boolean estActif,
        Instant prochainEnvoiAt,
        Instant createdAt
) {
}
