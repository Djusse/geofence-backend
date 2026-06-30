package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Revenue slice for a single currency.
 * When all subscriptions share the same currency there will be exactly one entry.
 * When multiple currencies are in use, one entry per currency is returned so
 * amounts are never mixed across currencies.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-15
 */
public record TrancheDeviseV1(
        String devise,
        BigDecimal mrr,
        BigDecimal arr,
        BigDecimal variationMensuellePct,
        List<PointRevenuMensuelV1> evolution12Mois,
        List<RepartitionRevenuPlanV1> repartitionParPlan
) {
}
