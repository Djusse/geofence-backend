package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.ZoneRuleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.locationtech.jts.geom.Polygon;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for a polygonal geofence zone (PostGIS polygon).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Entity
@Table(name = "polygon_zone_rules")
public class PolygonZoneRuleEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    // A geospatial parameter may own several polygon zones (migration V25 dropped the
    // former unique constraint); the flag must therefore not be reintroduced here.
    @Column(name = "geospatial_parameter_id", nullable = false)
    private UUID geospatialParameterId;

    @Column(name = "name")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "zone_rule_type", nullable = false, length = 20)
    private ZoneRuleType zoneRuleType;

    @Column(name = "geom", nullable = false)
    private Polygon area;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public PolygonZoneRuleEntity() {
    }

    public PolygonZoneRuleEntity(
            UUID id, UUID geospatialParameterId, Polygon area,
            ZoneRuleType zoneRuleType, String name, Instant createdAt, Instant updatedAt
    ) {
        this.id = id;
        this.geospatialParameterId = geospatialParameterId;
        this.area = area;
        this.zoneRuleType = zoneRuleType;
        this.name = name;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getGeospatialParameterId() { return geospatialParameterId; }
    public void setGeospatialParameterId(UUID geospatialParameterId) { this.geospatialParameterId = geospatialParameterId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public ZoneRuleType getZoneRuleType() { return zoneRuleType; }
    public void setZoneRuleType(ZoneRuleType zoneRuleType) { this.zoneRuleType = zoneRuleType; }
    public Polygon getArea() { return area; }
    public void setArea(Polygon area) { this.area = area; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
