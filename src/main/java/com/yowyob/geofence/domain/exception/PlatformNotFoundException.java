package com.yowyob.geofence.domain.exception;

/**
 * Raised when a platform cannot be found.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class PlatformNotFoundException extends RuntimeException {
    public PlatformNotFoundException(String message) {
        super(message);
    }
}
