package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Simplified parameter summary nested under {@link ObjetSurveilleV1}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ParametreV1(
        UUID id,
        String nom,
        String type,
        String derniereValeur,
        Instant updatedAt
) {
}
