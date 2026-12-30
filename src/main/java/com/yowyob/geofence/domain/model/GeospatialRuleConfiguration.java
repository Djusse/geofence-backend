package com.yowyob.geofence.domain.model;

import java.util.List;

/**
 * Read model aggregating the geospatial rules configured on a parameter.
 *
 * <p>A parameter may carry several circle zones and several polygon zones (migration V25),
 * so the read model exposes lists. The historical single-zone accessors are preserved for
 * convenience and return the first zone when present.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record GeospatialRuleConfiguration(
        List<CircleZoneRule> circleZones,
        List<PolygonZoneRule> polygonZones,
        PredefinedRoute route
) {
    public GeospatialRuleConfiguration {
        circleZones = circleZones == null ? List.of() : List.copyOf(circleZones);
        polygonZones = polygonZones == null ? List.of() : List.copyOf(polygonZones);
    }

    public static GeospatialRuleConfiguration empty() {
        return new GeospatialRuleConfiguration(List.of(), List.of(), null);
    }

    public CircleZoneRule circleZone() {
        return circleZones.isEmpty() ? null : circleZones.get(0);
    }

    public PolygonZoneRule polygonZone() {
        return polygonZones.isEmpty() ? null : polygonZones.get(0);
    }
}
