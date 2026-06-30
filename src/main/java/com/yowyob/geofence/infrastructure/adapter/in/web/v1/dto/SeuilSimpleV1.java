package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * V1 DTO for simple threshold rule (SEUIL_SIMPLE).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record SeuilSimpleV1(
        String type,  // Always "SEUIL_SIMPLE"
        UUID id,
        UUID parametreId,
        String direction,  // "min" | "max"
        BigDecimal valeur,
        String severite,  // "avertissement" | "critique"
        boolean estActif,
        Instant createdAt,
        Instant updatedAt
) {
}
