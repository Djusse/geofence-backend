package com.yowyob.geofence.domain.exception;

/**
 * Raised when an object image cannot be found.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public class ObjectImageNotFoundException extends RuntimeException {
    public ObjectImageNotFoundException(String message) {
        super(message);
    }
}
