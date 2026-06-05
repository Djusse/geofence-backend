package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.ParameterType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.locationtech.jts.geom.Point;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for parameter measurement history.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Entity
@Table(name = "parameter_measurements")
public class ParameterMeasurementEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "parameter_id", nullable = false)
    private UUID parameterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "parameter_type", nullable = false, length = 20)
    private ParameterType parameterType;

    @Column(name = "numeric_value", precision = 38, scale = 6)
    private BigDecimal numericValue;

    @Column(name = "string_value", length = 2000)
    private String stringValue;

    @Column(name = "geo_point", columnDefinition = "geometry(Point,4326)")
    private Point geoPoint;

    @Column(name = "raw_json", columnDefinition = "TEXT")
    private String rawJson;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "occurrence_count", nullable = false)
    private int occurrenceCount;

    protected ParameterMeasurementEntity() {
    }

    public ParameterMeasurementEntity(
            UUID id,
            UUID parameterId,
            ParameterType parameterType,
            BigDecimal numericValue,
            String stringValue,
            Point geoPoint,
            String rawJson,
            Instant recordedAt,
            int occurrenceCount
    ) {
        this.id = id;
        this.parameterId = parameterId;
        this.parameterType = parameterType;
        this.numericValue = numericValue;
        this.stringValue = stringValue;
        this.geoPoint = geoPoint;
        this.rawJson = rawJson;
        this.recordedAt = recordedAt;
        this.occurrenceCount = occurrenceCount;
    }

    public UUID getId() { return id; }
    public UUID getParameterId() { return parameterId; }
    public ParameterType getParameterType() { return parameterType; }
    public BigDecimal getNumericValue() { return numericValue; }
    public String getStringValue() { return stringValue; }
    public Point getGeoPoint() { return geoPoint; }
    public String getRawJson() { return rawJson; }
    public Instant getRecordedAt() { return recordedAt; }
    public int getOccurrenceCount() { return occurrenceCount; }

    public void setOccurrenceCount(int occurrenceCount) {
        this.occurrenceCount = occurrenceCount;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
