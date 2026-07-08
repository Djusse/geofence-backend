package com.yowyob.geofence.domain.exception;

/**
 * Thrown when a platform object cannot be found.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class PlatformObjectNotFoundException extends RuntimeException {
    public PlatformObjectNotFoundException(String message) {
        super(message);
    }
}
