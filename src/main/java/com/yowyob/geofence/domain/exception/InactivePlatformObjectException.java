package com.yowyob.geofence.domain.exception;

/**
 * Thrown when an operation requires an active platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class InactivePlatformObjectException extends RuntimeException {
    public InactivePlatformObjectException(String message) {
        super(message);
    }
}
