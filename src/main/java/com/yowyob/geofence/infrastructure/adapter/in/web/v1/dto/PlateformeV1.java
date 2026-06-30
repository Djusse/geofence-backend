package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Platform organisation profile for {@code GET /v1/plateforme}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PlateformeV1(
        UUID id,
        String nom,
        String description,
        String emailContact,
        String planAbonnementId,
        boolean estActive,
        Instant createdAt,
        Instant updatedAt
) {
}
