package com.yowyob.geofence.domain.exception;

/**
 * Exception thrown when a subscription is not found.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class SubscriptionNotFoundException extends RuntimeException {
    public SubscriptionNotFoundException(String message) {
        super(message);
    }
}
