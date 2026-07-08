package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.locationtech.jts.geom.LineString;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for a predefined route (PostGIS linestring path).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Entity
@Table(name = "predefined_routes")
public class PredefinedRouteEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "geospatial_parameter_id", nullable = false, unique = true)
    private UUID geospatialParameterId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "tolerance_meters", nullable = false)
    private int toleranceMeters;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "geom", nullable = false)
    private LineString path;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public PredefinedRouteEntity() {
    }

    public PredefinedRouteEntity(
            UUID id, UUID geospatialParameterId, String name, LineString path,
            int toleranceMeters, boolean active, Instant createdAt, Instant updatedAt
    ) {
        this.id = id;
        this.geospatialParameterId = geospatialParameterId;
        this.name = name;
        this.path = path;
        this.toleranceMeters = toleranceMeters;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getGeospatialParameterId() { return geospatialParameterId; }
    public void setGeospatialParameterId(UUID geospatialParameterId) { this.geospatialParameterId = geospatialParameterId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getToleranceMeters() { return toleranceMeters; }
    public void setToleranceMeters(int toleranceMeters) { this.toleranceMeters = toleranceMeters; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LineString getPath() { return path; }
    public void setPath(LineString path) { this.path = path; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
