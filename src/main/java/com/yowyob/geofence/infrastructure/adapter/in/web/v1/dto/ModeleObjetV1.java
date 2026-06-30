package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Object template for platform admins.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ModeleObjetV1(
        UUID id,
        UUID plateformeId,
        String nom,
        String description,
        List<Object> typesParametres,
        Instant createdAt,
        Instant updatedAt
) {
}
