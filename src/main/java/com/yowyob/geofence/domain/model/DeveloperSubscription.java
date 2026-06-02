package com.yowyob.geofence.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Subscription class for developers.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class DeveloperSubscription extends Subscription {
    private final Integer maxPlatforms;
    private final Integer maxObjectsPerPlatform;

    public DeveloperSubscription(
            UUID id,
            UUID userId,
            String name,
            BigDecimal pricePerMonth,
            boolean active,
            Instant expirationDate,
            Instant createdAt,
            Instant updatedAt,
            Integer maxPlatforms,
            Integer maxObjectsPerPlatform
    ) {
        super(id, userId, name, pricePerMonth, active, expirationDate, createdAt, updatedAt);
        this.maxPlatforms = maxPlatforms;
        this.maxObjectsPerPlatform = maxObjectsPerPlatform;
    }

    public Integer maxPlatforms() {
        return maxPlatforms;
    }

    public Integer maxObjectsPerPlatform() {
        return maxObjectsPerPlatform;
    }
}
