package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * SuperAdmin revenue snapshot computed from persisted subscriptions.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ChiffreAffairesV1(
        BigDecimal mrr,
        BigDecimal arr,
        BigDecimal variationMensuellePct,
        String devise,
        List<PointRevenuMensuelV1> evolution12Mois,
        List<RepartitionRevenuPlanV1> repartitionParPlan
) {
}
