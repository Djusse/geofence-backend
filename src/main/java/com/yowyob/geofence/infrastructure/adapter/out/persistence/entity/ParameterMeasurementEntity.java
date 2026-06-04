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
 * JPA entity for a stored parameter measurement (time series).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Entity
@Table(name = "parameter_measurements")
public class ParameterMeasurementEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "parameter_id", nullable = false)
    private UUID parameterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "parameter_type", nullable = false, length = 20)
    private ParameterType parameterType;

    @Column(name = "numeric_value")
    private BigDecimal numericValue;

    @Column(name = "string_value", length = 255)
    private String stringValue;

    @Column(name = "geo_point")
    private Point geoPoint;

    @Column(name = "raw_json", columnDefinition = "text")
    private String rawJson;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    public ParameterMeasurementEntity() {
    }

    public ParameterMeasurementEntity(
            UUID id,
            UUID parameterId,
            ParameterType parameterType,
            BigDecimal numericValue,
            String stringValue,
            Point geoPoint,
            String rawJson,
            Instant recordedAt
    ) {
        this.id = id;
        this.parameterId = parameterId;
        this.parameterType = parameterType;
        this.numericValue = numericValue;
        this.stringValue = stringValue;
        this.geoPoint = geoPoint;
        this.rawJson = rawJson;
        this.recordedAt = recordedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getParameterId() { return parameterId; }
    public void setParameterId(UUID parameterId) { this.parameterId = parameterId; }
    public ParameterType getParameterType() { return parameterType; }
    public void setParameterType(ParameterType parameterType) { this.parameterType = parameterType; }
    public BigDecimal getNumericValue() { return numericValue; }
    public void setNumericValue(BigDecimal numericValue) { this.numericValue = numericValue; }
    public String getStringValue() { return stringValue; }
    public void setStringValue(String stringValue) { this.stringValue = stringValue; }
    public Point getGeoPoint() { return geoPoint; }
    public void setGeoPoint(Point geoPoint) { this.geoPoint = geoPoint; }
    public String getRawJson() { return rawJson; }
    public void setRawJson(String rawJson) { this.rawJson = rawJson; }
    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
}
