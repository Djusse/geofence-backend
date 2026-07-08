package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * V1 DTO for trend rule (TENDANCE).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record RegleTendanceV1(
        String type,              // Always "TENDANCE"
        UUID id,
        UUID parametreId,
        String direction,         // "hausse" | "baisse" | "variation"
        BigDecimal deltaValeur,   // percentage
        int fenetreSecondes,      // window in seconds
        String severite,          // "avertissement" | "critique"
        boolean estActif,
        Instant createdAt,
        Instant updatedAt
) {
}
