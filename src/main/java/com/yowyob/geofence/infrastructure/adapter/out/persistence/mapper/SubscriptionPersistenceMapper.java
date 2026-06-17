package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.DeveloperSubscriptionEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.IndividualSubscriptionEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SubscriptionEntity;

/**
 * Mapper between Subscription domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class SubscriptionPersistenceMapper {

    private SubscriptionPersistenceMapper() {
    }

    public static Subscription toDomain(SubscriptionEntity entity) {
        if (entity == null) {
            return null;
        }
        if (entity instanceof IndividualSubscriptionEntity individualEntity) {
            return new IndividualSubscription(
                    individualEntity.getId(),
                    individualEntity.getUserId(),
                    individualEntity.getName(),
                    individualEntity.getPricePerMonth(),
                    individualEntity.isActive(),
                    individualEntity.getExpirationDate(),
                    individualEntity.getCreatedAt(),
                    individualEntity.getUpdatedAt(),
                    individualEntity.getMaxObjects(),
                    individualEntity.getMaxParametersPerObject()
            );
        } else if (entity instanceof DeveloperSubscriptionEntity developerEntity) {
            return new DeveloperSubscription(
                    developerEntity.getId(),
                    developerEntity.getUserId(),
                    developerEntity.getName(),
                    developerEntity.getPricePerMonth(),
                    developerEntity.isActive(),
                    developerEntity.getExpirationDate(),
                    developerEntity.getCreatedAt(),
                    developerEntity.getUpdatedAt(),
                    developerEntity.getMaxObjectsPerPlatform(),
                    developerEntity.getMaxParametersPerObject()
            );
        }
        throw new IllegalArgumentException("Unknown subscription entity class: " + entity.getClass().getName());
    }

    public static SubscriptionEntity toEntity(Subscription domain) {
        if (domain == null) {
            return null;
        }
        if (domain instanceof IndividualSubscription individualDomain) {
            return new IndividualSubscriptionEntity(
                    individualDomain.id(),
                    individualDomain.userId(),
                    individualDomain.name(),
                    individualDomain.pricePerMonth(),
                    individualDomain.isActive(),
                    individualDomain.expirationDate(),
                    individualDomain.createdAt(),
                    individualDomain.updatedAt(),
                    individualDomain.maxObjects(),
                    individualDomain.maxParametersPerObject()
            );
        } else if (domain instanceof DeveloperSubscription developerDomain) {
            return new DeveloperSubscriptionEntity(
                    developerDomain.id(),
                    developerDomain.userId(),
                    developerDomain.name(),
                    developerDomain.pricePerMonth(),
                    developerDomain.isActive(),
                    developerDomain.expirationDate(),
                    developerDomain.createdAt(),
                    developerDomain.updatedAt(),
                    developerDomain.maxObjectsPerPlatform(),
                    developerDomain.maxParametersPerObject()
            );
        }
        throw new IllegalArgumentException("Unknown subscription domain class: " + domain.getClass().getName());
    }
}
