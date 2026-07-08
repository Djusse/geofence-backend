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
    Subscription subscribeIndividual(
            UUID userId,
            String name,
            BigDecimal price,
            Instant expirationDate,
            Integer maxObjects,
            Integer maxParametersPerObject
    );

    Subscription subscribeDeveloper(
            UUID userId,
            String name,
            BigDecimal price,
            Instant expirationDate,
            Integer maxObjectsPerPlatform,
            Integer maxParametersPerObject
    );
}
