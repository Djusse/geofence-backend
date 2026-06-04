package com.yowyob.geofence.domain.exception;

/**
 * Raised when a developer exceeds their active subscription platform limit.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class PlatformLimitExceededException extends RuntimeException {
    public PlatformLimitExceededException(String message) {
        super(message);
    }
}
