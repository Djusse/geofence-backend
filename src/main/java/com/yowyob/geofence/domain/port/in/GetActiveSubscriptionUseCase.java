package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Subscription;

import java.util.Optional;
import java.util.UUID;

/**
 * Use case to retrieve a user's active subscription.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface GetActiveSubscriptionUseCase {
    Optional<Subscription> getActiveSubscription(UUID userId);

    default Optional<Subscription> getActiveSubscription(UUID userId, String userToken) {
        return getActiveSubscription(userId);
    }
}
