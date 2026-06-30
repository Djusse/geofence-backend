package com.yowyob.geofence.infrastructure.adapter.out.cache.dto;

import com.yowyob.geofence.domain.model.ParameterType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JSON-serializable snapshot of an {@link com.yowyob.geofence.domain.model.ObjectParameter}.
 */
public record CachedParameterDto(
        UUID id,
        UUID objectId,
        String name,
        String lastValue,
        ParameterType parameterType,
        BigDecimal storagePrecision,
        Instant createdAt,
        Instant updatedAt
) {}
