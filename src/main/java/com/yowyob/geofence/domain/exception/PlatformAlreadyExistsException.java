package com.yowyob.geofence.domain.exception;

/**
 * Raised when a developer tries to create a platform with a duplicate name.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class PlatformAlreadyExistsException extends RuntimeException {
    public PlatformAlreadyExistsException(String message) {
        super(message);
    }
}
