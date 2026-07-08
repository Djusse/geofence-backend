package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents subscription details and limits fetched from the Kernel service catalog.
 *
 * @param id          the subscription unique identifier
 * @param entityId    the user or organization identifier
 * @param planCode    the code of the commercial plan subscribed
 * @param status      the subscription status (e.g., "ACTIVE", "EXPIRED", "SUSPENDED")
 * @param maxPlatforms maximum platforms allowed
 * @param maxObjects  maximum devices or monitored objects allowed
 * @param maxParameters maximum monitored parameters allowed per object
 * @param expiresAt   expiration timestamp
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public record KernelSubscription(
        UUID id,
        UUID entityId,
        String planCode,
        String status,
        int maxPlatforms,
        int maxObjects,
        int maxParameters,
        Instant expiresAt
) {
    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(status) && (expiresAt == null || expiresAt.isAfter(Instant.now()));
    }
}
