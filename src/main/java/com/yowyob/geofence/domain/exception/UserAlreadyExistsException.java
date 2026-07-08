package com.yowyob.geofence.domain.exception;

/**
 * Raised when email or username is already used.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class UserAlreadyExistsException extends RuntimeException {

    public UserAlreadyExistsException(String message) {
        super(message);
    }
}
