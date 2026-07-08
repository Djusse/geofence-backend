package com.yowyob.geofence.domain.model;

import java.util.Optional;

/**
 * Read model aggregating the (at most one) numeric rule configured on a parameter.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record NumericRuleConfiguration(
        SimpleThresholdRule simpleThreshold,
        DynamicThresholdRule dynamicThreshold,
        TrendRule trend
) {
    public static NumericRuleConfiguration empty() {
        return new NumericRuleConfiguration(null, null, null);
    }

    public Optional<SimpleThresholdRule> simpleThresholdOpt() {
        return Optional.ofNullable(simpleThreshold);
    }

    public Optional<DynamicThresholdRule> dynamicThresholdOpt() {
        return Optional.ofNullable(dynamicThreshold);
    }

    public Optional<TrendRule> trendOpt() {
        return Optional.ofNullable(trend);
    }

    public boolean hasAny() {
        return simpleThreshold != null || dynamicThreshold != null || trend != null;
    }
}
