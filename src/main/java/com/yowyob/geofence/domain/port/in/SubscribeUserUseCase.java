package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Subscription;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Use case to purchase or assign a subscription to a user.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface SubscribeUserUseCase {
    /** @param currency currency of {@code price}, or {@code null} when unknown */
    Subscription subscribeIndividual(
            UUID userId,
            String name,
            BigDecimal price,
            String currency,
            Instant expirationDate,
            Integer maxObjects,
            Integer maxParametersPerObject
    );

    default Subscription subscribeIndividual(
            UUID userId,
            String name,
            BigDecimal price,
            Instant expirationDate,
            Integer maxObjects,
            Integer maxParametersPerObject
    ) {
        return subscribeIndividual(userId, name, price, null, expirationDate, maxObjects, maxParametersPerObject);
    }

    /** @param currency currency of {@code price}, or {@code null} when unknown */
    Subscription subscribeDeveloper(
            UUID userId,
            String name,
            BigDecimal price,
            String currency,
            Instant expirationDate,
            Integer maxObjectsPerPlatform,
            Integer maxParametersPerObject
    );

    default Subscription subscribeDeveloper(
            UUID userId,
            String name,
            BigDecimal price,
            Instant expirationDate,
            Integer maxObjectsPerPlatform,
            Integer maxParametersPerObject
    ) {
        return subscribeDeveloper(userId, name, price, null, expirationDate, maxObjectsPerPlatform, maxParametersPerObject);
    }
}
