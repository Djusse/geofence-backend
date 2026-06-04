package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.locationtech.jts.geom.Polygon;

import java.time.Instant;
import java.util.UUID;

/**
 * Polygonal geofence zone.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public final class PolygonZoneRule {

    private final UUID id;
    private final UUID geospatialParameterId;
    private final Polygon area;
    private final ZoneRuleType zoneRuleType;
    private final Instant createdAt;
    private final Instant updatedAt;

    public PolygonZoneRule(
            UUID id,
            UUID geospatialParameterId,
            Polygon area,
            ZoneRuleType zoneRuleType,
            Instant createdAt,
            Instant updatedAt
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Rule ID cannot be null");
        }
        if (geospatialParameterId == null) {
            throw new IllegalArgumentException("Geospatial parameter ID cannot be null");
        }
        if (area == null || area.isEmpty()) {
            throw new InvalidRuleConfigurationException("polygon area is required");
        }
        if (area.getExteriorRing().getNumPoints() < 4) {
            throw new InvalidRuleConfigurationException("polygon must have at least 3 distinct vertices");
        }
        if (!area.isValid()) {
            throw new InvalidRuleConfigurationException("polygon geometry is invalid (self-intersecting or unclosed)");
        }
        if (zoneRuleType == null) {
            throw new InvalidRuleConfigurationException("zone_rule_type is required");
        }
        this.id = id;
        this.geospatialParameterId = geospatialParameterId;
        this.area = area;
        this.zoneRuleType = zoneRuleType;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static PolygonZoneRule create(
            UUID geospatialParameterId, Polygon area, ZoneRuleType zoneRuleType
    ) {
        Instant now = Instant.now();
        return new PolygonZoneRule(
                UUID.randomUUID(), geospatialParameterId, area, zoneRuleType, now, now
        );
    }

    public UUID id() { return id; }
    public UUID geospatialParameterId() { return geospatialParameterId; }
    public Polygon area() { return area; }
    public ZoneRuleType zoneRuleType() { return zoneRuleType; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
}
