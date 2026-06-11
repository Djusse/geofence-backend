package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Subscription plan limits exposed on {@code /v1}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record LimitesPlanV1(
        int maxObjets,
        int maxParametresParObjet,
        int maxAppareils,
        int retentionDonneeJours,
        int maxAlertesParJour,
        Integer maxUtilisateurs,
        int limiteTauxApiParMinute
) {
}
