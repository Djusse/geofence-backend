package com.yowyob.geofence.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Geometry;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "measurements")
@IdClass(MeasurementId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeasurementEntity {

    @Id
    @Column(name = "time", nullable = false)
    private OffsetDateTime time;

    @Id
    @Column(name = "object_id", nullable = false)
    private UUID objectId;

    @Id
    @Column(name = "parameter_id", nullable = false)
    private UUID parameterId;

    @Column(name = "value_numeric")
    private Double valueNumeric;

    @Column(name = "value_text")
    private String valueText;

    @Column(name = "value_geom", columnDefinition = "geometry(Geometry, 4326)")
    private Geometry valueGeom; // PostGIS point, polygon, etc.

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "jsonb")
    private Map<String, Object> metadata;
}
