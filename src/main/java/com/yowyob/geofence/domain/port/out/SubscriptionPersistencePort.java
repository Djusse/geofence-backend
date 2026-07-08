package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.Subscription;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port interface for persisting and querying user subscriptions.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface SubscriptionPersistencePort {
    Subscription save(Subscription subscription);
    Optional<Subscription> findActiveByUserId(UUID userId);
    List<Subscription> findAllByUserId(UUID userId);

    List<Subscription> findAllActive();

    List<Subscription> findAllOrderByCreatedAtAsc();
}
