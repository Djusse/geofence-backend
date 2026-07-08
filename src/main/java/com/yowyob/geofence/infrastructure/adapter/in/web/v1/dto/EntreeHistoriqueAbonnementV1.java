package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Subscription plan change history entry for the {@code /v1} façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record EntreeHistoriqueAbonnementV1(
        UUID id,
        UUID abonnementId,
        String ancienPlanId,
        String nouveauPlanId,
        String raisonChangement,
        Instant changedAt
) {
}
