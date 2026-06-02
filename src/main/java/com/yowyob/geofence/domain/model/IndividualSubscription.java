package com.yowyob.geofence.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Subscription class for individual users.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class IndividualSubscription extends Subscription {
    private final Integer maxObjects;

    public IndividualSubscription(
            UUID id,
            UUID userId,
            String name,
            BigDecimal pricePerMonth,
            boolean active,
            Instant expirationDate,
            Instant createdAt,
            Instant updatedAt,
            Integer maxObjects
    ) {
        super(id, userId, name, pricePerMonth, active, expirationDate, createdAt, updatedAt);
        this.maxObjects = maxObjects;
    }

    public Integer maxObjects() {
        return maxObjects;
    }
}
