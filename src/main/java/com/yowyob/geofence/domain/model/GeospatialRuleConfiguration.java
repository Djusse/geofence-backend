package com.yowyob.geofence.domain.model;

/**
 * Read model aggregating the geospatial rules configured on a parameter
 * (a circle zone, a polygon zone and/or a predefined route).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record GeospatialRuleConfiguration(
        CircleZoneRule circleZone,
        PolygonZoneRule polygonZone,
        PredefinedRoute route
) {
    public static GeospatialRuleConfiguration empty() {
        return new GeospatialRuleConfiguration(null, null, null);
    }
}
