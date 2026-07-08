package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * SuperAdmin revenue snapshot computed from persisted subscriptions.
 *
 * <p>When all subscriptions share the same currency, {@code parDevise} contains
 * exactly one entry.  When multiple currencies are present, one entry per
 * currency is returned so amounts are never summed across different currencies.
 *
 * <p>The legacy flat fields ({@code mrr}, {@code arr}, etc.) are kept for
 * backwards compatibility and always reflect the first (or only) currency slice.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ChiffreAffairesV1(
        // Legacy flat fields — first currency slice (backwards compat)
        BigDecimal mrr,
        BigDecimal arr,
        BigDecimal variationMensuellePct,
        String devise,
        List<PointRevenuMensuelV1> evolution12Mois,
        List<RepartitionRevenuPlanV1> repartitionParPlan,
        // Multi-currency breakdown — one entry per currency found
        List<TrancheDeviseV1> parDevise
) {
}
