package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Persistence entity for developer subscriptions.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@DiscriminatorValue("DEVELOPER")
public class DeveloperSubscriptionEntity extends SubscriptionEntity {

    @Column(name = "max_platforms")
    private Integer maxPlatforms;

    @Column(name = "max_objects_per_platform")
    private Integer maxObjectsPerPlatform;

    public DeveloperSubscriptionEntity() {
    }

    public DeveloperSubscriptionEntity(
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

    public Integer getMaxPlatforms() {
        return maxPlatforms;
    }

    public void setMaxPlatforms(Integer maxPlatforms) {
        this.maxPlatforms = maxPlatforms;
    }

    public Integer getMaxObjectsPerPlatform() {
        return maxObjectsPerPlatform;
    }

    public void setMaxObjectsPerPlatform(Integer maxObjectsPerPlatform) {
        this.maxObjectsPerPlatform = maxObjectsPerPlatform;
    }
}
