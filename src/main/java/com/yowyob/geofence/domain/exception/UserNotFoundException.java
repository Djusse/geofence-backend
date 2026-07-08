package com.yowyob.geofence.domain.exception;

/**
 * Raised when a user cannot be found.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String message) {
        super(message);
    }
}
