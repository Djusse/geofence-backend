package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.KernelSubscription;

import java.util.Optional;
import java.util.UUID;

/**
 * Outgoing port to query, create or synchronize billing plans and subscriptions
 * with the Yowyob Kernel.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public interface KernelSubscriptionPort {

    /**
     * Fetches the active commercial subscription details for an organization or user.
     *
     * @param entityId  organizationId or userId
     * @param userToken Bearer token of the current user
     * @return the subscription details if found
     */
    Optional<KernelSubscription> getSubscription(UUID entityId, String userToken);
}
