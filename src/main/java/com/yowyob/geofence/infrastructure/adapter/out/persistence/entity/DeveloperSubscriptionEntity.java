package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Persistence entity for developer subscriptions.
 * max_platforms is removed: one developer = one platform by design.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@DiscriminatorValue("DEVELOPER")
public class DeveloperSubscriptionEntity extends SubscriptionEntity {

    @Column(name = "max_objects_per_platform")
    private Integer maxObjectsPerPlatform;

    @Column(name = "max_parameters_per_object")
    private Integer maxParametersPerObject;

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
            Integer maxObjectsPerPlatform,
            Integer maxParametersPerObject
    ) {
        super(id, userId, name, pricePerMonth, active, expirationDate, createdAt, updatedAt);
        this.maxObjectsPerPlatform = maxObjectsPerPlatform;
        this.maxParametersPerObject = maxParametersPerObject;
    }

    public Integer getMaxObjectsPerPlatform() {
        return maxObjectsPerPlatform;
    }

    public void setMaxObjectsPerPlatform(Integer maxObjectsPerPlatform) {
        this.maxObjectsPerPlatform = maxObjectsPerPlatform;
    }

    public Integer getMaxParametersPerObject() {
        return maxParametersPerObject;
    }

    public void setMaxParametersPerObject(Integer maxParametersPerObject) {
        this.maxParametersPerObject = maxParametersPerObject;
    }
}
