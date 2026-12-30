package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.locationtech.jts.geom.Polygon;

import java.nio.charset.StandardCharsets;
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
    /**
     * Optional human readable zone name. Several polygon zones may exist on the same parameter,
     * so the name is the only way for the caller to tell them apart in the API.
     */
    private final String name;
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
        this(id, geospatialParameterId, area, zoneRuleType, null, createdAt, updatedAt);
    }

    public PolygonZoneRule(
            UUID id,
            UUID geospatialParameterId,
            Polygon area,
            ZoneRuleType zoneRuleType,
            String name,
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
        this.name = name == null || name.isBlank() ? null : name.trim();
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static PolygonZoneRule create(
            UUID geospatialParameterId, Polygon area, ZoneRuleType zoneRuleType
    ) {
        return create(geospatialParameterId, area, zoneRuleType, null);
    }

    public static PolygonZoneRule create(
            UUID geospatialParameterId, Polygon area, ZoneRuleType zoneRuleType, String name
    ) {
        Instant now = Instant.now();
        return new PolygonZoneRule(
                stableId(geospatialParameterId, area, zoneRuleType, name),
                geospatialParameterId, area, zoneRuleType, name, now, now
        );
    }

    /**
     * Same definition, same id: sending an unchanged configuration again keeps the alert state of
     * the zone, instead of raising a second alert for an object that has not moved.
     */
    private static UUID stableId(
            UUID geospatialParameterId, Polygon area, ZoneRuleType zoneRuleType, String name
    ) {
        String definition = "polygon|" + geospatialParameterId + '|' + area
                + '|' + zoneRuleType + '|' + (name == null ? "" : name.trim());
        return UUID.nameUUIDFromBytes(definition.getBytes(StandardCharsets.UTF_8));
    }

    public UUID id() { return id; }
    public UUID geospatialParameterId() { return geospatialParameterId; }
    public Polygon area() { return area; }
    public ZoneRuleType zoneRuleType() { return zoneRuleType; }
    public String name() { return name; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
}
