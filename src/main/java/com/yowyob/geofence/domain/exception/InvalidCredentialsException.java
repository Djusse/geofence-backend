package com.yowyob.geofence.domain.exception;

/**
 * Raised when provided credentials are invalid.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
