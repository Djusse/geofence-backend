package com.yowyob.geofence.domain.exception;

/**
 * Raised when an alert cannot be found.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public class AlertNotFoundException extends RuntimeException {
    public AlertNotFoundException(String message) {
        super(message);
    }
}
