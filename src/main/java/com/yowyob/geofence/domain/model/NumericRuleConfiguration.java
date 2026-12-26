package com.yowyob.geofence.domain.model;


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
}
