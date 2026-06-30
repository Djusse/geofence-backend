package com.yowyob.geofence.infrastructure.adapter.out.cache.dto;

import com.yowyob.geofence.domain.model.ParameterType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JSON-serializable snapshot of the last stored {@link com.yowyob.geofence.domain.model.ParameterMeasurement}.
 */
public record CachedMeasurementDto(
        UUID id,
        UUID parameterId,
        ParameterType parameterType,
        BigDecimal numericValue,
        String stringValue,
        Double longitude,
        Double latitude,
        String rawJson,
        Instant recordedAt,
        int occurrenceCount
) {}
