package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Persistence entity for individual user subscriptions.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@DiscriminatorValue("INDIVIDUAL")
public class IndividualSubscriptionEntity extends SubscriptionEntity {

    @Column(name = "max_objects")
    private Integer maxObjects;

    public IndividualSubscriptionEntity() {
    }

    public IndividualSubscriptionEntity(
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

    public Integer getMaxObjects() {
        return maxObjects;
    }

    public void setMaxObjects(Integer maxObjects) {
        this.maxObjects = maxObjects;
    }
}
