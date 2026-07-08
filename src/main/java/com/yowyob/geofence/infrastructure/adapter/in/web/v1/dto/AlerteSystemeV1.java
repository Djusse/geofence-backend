package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * System-level alert for SuperAdmin monitoring.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record AlerteSystemeV1(
        UUID id,
        String type,
        String message,
        String cible,
        String statut,
        Instant createdAt
) {
}
