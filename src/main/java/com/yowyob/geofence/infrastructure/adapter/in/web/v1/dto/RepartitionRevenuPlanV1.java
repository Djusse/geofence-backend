package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;

/**
 * Active subscription revenue grouped by plan name.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record RepartitionRevenuPlanV1(
        String plan,
        long abonnementsActifs,
        BigDecimal montantMensuel
) {
}
