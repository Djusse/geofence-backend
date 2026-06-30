package com.yowyob.geofence.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A numeric parameter with a mandatory storage precision (minimum delta to persist
 * a new measurement in history).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class NumericParameter extends ObjectParameter {

    private final BigDecimal storagePrecision;

    public NumericParameter(
            UUID id,
            UUID objectId,
            String name,
            String lastValue,
            BigDecimal storagePrecision,
            Instant createdAt,
            Instant updatedAt
    ) {
        super(id, objectId, name, lastValue, ParameterType.NUMERIC, createdAt, updatedAt);
        if (storagePrecision == null || storagePrecision.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("storagePrecision must be positive");
        }
        this.storagePrecision = storagePrecision;
    }

    public static NumericParameter create(
            UUID objectId,
            String name,
            String lastValue,
            BigDecimal storagePrecision
    ) {
        Instant now = Instant.now();
        return new NumericParameter(
                UUID.randomUUID(), objectId, name, lastValue, storagePrecision, now, now
        );
    }

    public BigDecimal storagePrecision() {
        return storagePrecision;
    }
}
