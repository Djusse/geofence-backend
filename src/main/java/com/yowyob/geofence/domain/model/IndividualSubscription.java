package com.yowyob.geofence.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Subscription for individual users.
 * Carries {@code maxObjects} and {@code maxParametersPerObject}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class IndividualSubscription extends Subscription {
    private Integer maxObjects;
    private Integer maxParametersPerObject;

    public void updateLimits(Integer maxObjects, Integer maxParametersPerObject) {
        this.maxObjects = maxObjects;
        this.maxParametersPerObject = maxParametersPerObject;
    }

    public IndividualSubscription(
            UUID id,
            UUID userId,
            String name,
            BigDecimal pricePerMonth,
            boolean active,
            Instant expirationDate,
            Instant createdAt,
            Instant updatedAt,
            Integer maxObjects,
            Integer maxParametersPerObject
    ) {
        super(id, userId, name, pricePerMonth, active, expirationDate, createdAt, updatedAt);
        this.maxObjects = maxObjects;
        this.maxParametersPerObject = maxParametersPerObject;
    }

    public Integer maxObjects() {
        return maxObjects;
    }

    public Integer maxParametersPerObject() {
        return maxParametersPerObject;
    }
}
