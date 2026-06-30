package com.yowyob.geofence.domain.exception;

/**
 * Thrown when an operation requires an active platform.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class InactivePlatformException extends RuntimeException {
    public InactivePlatformException(String message) {
        super(message);
    }
}
