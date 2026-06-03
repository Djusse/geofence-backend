package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.locationtech.jts.geom.LineString;

import java.time.Instant;
import java.util.UUID;

/**
 * Predefined route: an ordered path with a tolerance corridor (in metres).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public final class PredefinedRoute {

    private final UUID id;
    private final UUID geospatialParameterId;
    private final String name;
    private final LineString path;
    private final int toleranceMeters;
    private final boolean active;
    private final Instant createdAt;
    private final Instant updatedAt;

    public PredefinedRoute(
            UUID id,
            UUID geospatialParameterId,
            String name,
            LineString path,
            int toleranceMeters,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Rule ID cannot be null");
        }
        if (geospatialParameterId == null) {
            throw new IllegalArgumentException("Geospatial parameter ID cannot be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidRuleConfigurationException("route name is required");
        }
        if (name.trim().length() > 100) {
            throw new InvalidRuleConfigurationException("route name cannot exceed 100 characters");
        }
        if (path == null || path.isEmpty()) {
            throw new InvalidRuleConfigurationException("route path is required");
        }
        if (path.getNumPoints() < 2) {
            throw new InvalidRuleConfigurationException("route path must have at least 2 points");
        }
        if (toleranceMeters <= 0) {
            throw new InvalidRuleConfigurationException("tolerance_meters must be strictly positive");
        }
        this.id = id;
        this.geospatialParameterId = geospatialParameterId;
        this.name = name.trim();
        this.path = path;
        this.toleranceMeters = toleranceMeters;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static PredefinedRoute create(
            UUID geospatialParameterId, String name, LineString path, int toleranceMeters, boolean active
    ) {
        Instant now = Instant.now();
        return new PredefinedRoute(
                UUID.randomUUID(), geospatialParameterId, name, path, toleranceMeters, active, now, now
        );
    }

    public UUID id() { return id; }
    public UUID geospatialParameterId() { return geospatialParameterId; }
    public String name() { return name; }
    public LineString path() { return path; }
    public int toleranceMeters() { return toleranceMeters; }
    public boolean active() { return active; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
}
