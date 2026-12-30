package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.locationtech.jts.geom.Point;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

/**
 * Circular geofence zone: a centre point and a radius in metres.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public final class CircleZoneRule {

    private final UUID id;
    private final UUID geospatialParameterId;
    private final Point center;
    private final int radiusMeters;
    private final ZoneRuleType zoneRuleType;
    /**
     * Optional human readable zone name. Several circle zones may exist on the same parameter,
     * so the name is the only way for the caller to tell them apart in the API.
     */
    private final String name;
    private final Instant createdAt;
    private final Instant updatedAt;

    public CircleZoneRule(
            UUID id,
            UUID geospatialParameterId,
            Point center,
            int radiusMeters,
            ZoneRuleType zoneRuleType,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(id, geospatialParameterId, center, radiusMeters, zoneRuleType, null, createdAt, updatedAt);
    }

    public CircleZoneRule(
            UUID id,
            UUID geospatialParameterId,
            Point center,
            int radiusMeters,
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
        if (center == null || center.isEmpty()) {
            throw new InvalidRuleConfigurationException("center point is required");
        }
        if (radiusMeters <= 0) {
            throw new InvalidRuleConfigurationException("radius_meters must be strictly positive");
        }
        if (zoneRuleType == null) {
            throw new InvalidRuleConfigurationException("zone_rule_type is required");
        }
        this.id = id;
        this.geospatialParameterId = geospatialParameterId;
        this.center = center;
        this.radiusMeters = radiusMeters;
        this.zoneRuleType = zoneRuleType;
        this.name = name == null || name.isBlank() ? null : name.trim();
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static CircleZoneRule create(
            UUID geospatialParameterId, Point center, int radiusMeters, ZoneRuleType zoneRuleType
    ) {
        return create(geospatialParameterId, center, radiusMeters, zoneRuleType, null);
    }

    public static CircleZoneRule create(
            UUID geospatialParameterId, Point center, int radiusMeters, ZoneRuleType zoneRuleType, String name
    ) {
        Instant now = Instant.now();
        return new CircleZoneRule(
                stableId(geospatialParameterId, center, radiusMeters, zoneRuleType, name),
                geospatialParameterId, center, radiusMeters, zoneRuleType, name, now, now
        );
    }

    /**
     * Same definition, same id: sending an unchanged configuration again keeps the alert state of
     * the zone, instead of raising a second alert for an object that has not moved.
     */
    private static UUID stableId(
            UUID geospatialParameterId, Point center, int radiusMeters, ZoneRuleType zoneRuleType, String name
    ) {
        String definition = "circle|" + geospatialParameterId + '|' + center + '|' + radiusMeters
                + '|' + zoneRuleType + '|' + (name == null ? "" : name.trim());
        return UUID.nameUUIDFromBytes(definition.getBytes(StandardCharsets.UTF_8));
    }

    public UUID id() { return id; }
    public UUID geospatialParameterId() { return geospatialParameterId; }
    public Point center() { return center; }
    public int radiusMeters() { return radiusMeters; }
    public ZoneRuleType zoneRuleType() { return zoneRuleType; }
    public String name() { return name; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
}
