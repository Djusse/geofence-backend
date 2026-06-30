package com.yowyob.geofence.domain.exception;

/**
 * Thrown when the subscription object limit for a platform is reached.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class PlatformObjectLimitExceededException extends RuntimeException {
    public PlatformObjectLimitExceededException(String message) {
        super(message);
    }
}
