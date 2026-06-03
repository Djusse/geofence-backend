package com.yowyob.geofence.domain.exception;

/**
 * Thrown when a parameter cannot be found.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class ParameterNotFoundException extends RuntimeException {
    public ParameterNotFoundException(String message) {
        super(message);
    }
}
