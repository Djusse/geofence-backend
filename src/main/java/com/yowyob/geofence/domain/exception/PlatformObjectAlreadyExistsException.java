package com.yowyob.geofence.domain.exception;

/**
 * Thrown when an object external identifier already exists on the platform.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class PlatformObjectAlreadyExistsException extends RuntimeException {
    public PlatformObjectAlreadyExistsException(String message) {
        super(message);
    }
}
