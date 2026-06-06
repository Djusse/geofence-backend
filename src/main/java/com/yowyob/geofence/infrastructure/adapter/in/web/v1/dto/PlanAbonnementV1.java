package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Public subscription plan catalogue entry.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PlanAbonnementV1(
        String id,
        String nom,
        String description,
        BigDecimal prix,
        String devise,
        String periodeFacturation,
        String typePlan,
        LimitesPlanV1 limites,
        List<String> fonctionnalites,
        boolean estActif,
        Boolean estRecommande,
        Instant createdAt,
        Instant updatedAt
) {
}
