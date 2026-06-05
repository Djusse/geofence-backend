package com.yowyob.geofence.domain.model;

import org.locationtech.jts.geom.Point;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A single stored reading for a parameter (the measurement time series). Only the
 * column matching the parameter type is populated.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public final class ParameterMeasurement {

    private final UUID id;
    private final UUID parameterId;
    private final ParameterType parameterType;
    private final BigDecimal numericValue;
    private final String stringValue;
    private final Point geoPoint;
    private final String rawJson;
    private final Instant recordedAt;
    private final int occurrenceCount;

    public ParameterMeasurement(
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
        if (id == null) {
            throw new IllegalArgumentException("Measurement ID cannot be null");
        }
        if (parameterId == null) {
            throw new IllegalArgumentException("Parameter ID cannot be null");
        }
        if (parameterType == null) {
            throw new IllegalArgumentException("Parameter type cannot be null");
        }
        if (recordedAt == null) {
            throw new IllegalArgumentException("recordedAt cannot be null");
        }
        if (occurrenceCount < 1) {
            throw new IllegalArgumentException("occurrenceCount must be >= 1");
        }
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

    public static ParameterMeasurement numeric(UUID parameterId, BigDecimal value, String rawJson, Instant recordedAt) {
        return new ParameterMeasurement(
                UUID.randomUUID(), parameterId, ParameterType.NUMERIC, value, null, null, rawJson, recordedAt, 1
        );
    }

    public static ParameterMeasurement string(UUID parameterId, String value, String rawJson, Instant recordedAt) {
        return new ParameterMeasurement(
                UUID.randomUUID(), parameterId, ParameterType.STRING, null, value, null, rawJson, recordedAt, 1
        );
    }

    public static ParameterMeasurement geospatial(UUID parameterId, Point point, String rawJson, Instant recordedAt) {
        return new ParameterMeasurement(
                UUID.randomUUID(), parameterId, ParameterType.GEOSPATIAL, null, null, point, rawJson, recordedAt, 1
        );
    }

    public ParameterMeasurement withOccurrenceCount(int count) {
        return new ParameterMeasurement(
                id, parameterId, parameterType, numericValue, stringValue, geoPoint, rawJson, recordedAt, count
        );
    }

    public UUID id() { return id; }
    public UUID parameterId() { return parameterId; }
    public ParameterType parameterType() { return parameterType; }
    public BigDecimal numericValue() { return numericValue; }
    public String stringValue() { return stringValue; }
    public Point geoPoint() { return geoPoint; }
    public String rawJson() { return rawJson; }
    public Instant recordedAt() { return recordedAt; }
    public int occurrenceCount() { return occurrenceCount; }
}
