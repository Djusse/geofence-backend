package com.yowyob.geofence.domain.model;

/**
 * Identifies which rule kind produced an alert.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public enum RuleType {
    POSSIBLE_VALUE,
    SIMPLE_THRESHOLD,
    DYNAMIC_THRESHOLD,
    TREND,
    CIRCLE_ZONE,
    POLYGON_ZONE,
    ROUTE
}
