package com.yowyob.geofence.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Subscription for developers (one platform per developer).
 * Carries only {@code maxObjectsPerPlatform} and {@code maxParametersPerObject}
 * — the "max_platforms" concept is removed: one developer = one platform.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class DeveloperSubscription extends Subscription {
    private Integer maxObjectsPerPlatform;
    private Integer maxParametersPerObject;

    public void updateLimits(Integer maxObjectsPerPlatform, Integer maxParametersPerObject) {
        this.maxObjectsPerPlatform = maxObjectsPerPlatform;
        this.maxParametersPerObject = maxParametersPerObject;
    }

    public DeveloperSubscription(
            UUID id,
            UUID userId,
            String name,
            BigDecimal pricePerMonth,
            boolean active,
            Instant expirationDate,
            Instant createdAt,
            Instant updatedAt,
            Integer maxObjectsPerPlatform,
            Integer maxParametersPerObject
    ) {
        super(id, userId, name, pricePerMonth, active, expirationDate, createdAt, updatedAt);
        this.maxObjectsPerPlatform = maxObjectsPerPlatform;
        this.maxParametersPerObject = maxParametersPerObject;
    }

    public Integer maxObjectsPerPlatform() {
        return maxObjectsPerPlatform;
    }

    public Integer maxParametersPerObject() {
        return maxParametersPerObject;
    }
}
