package com.yowyob.geofence.domain.exception;

/**
 * Raised when an operation is attempted on an inactive account.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class InactiveAccountException extends RuntimeException {

    public InactiveAccountException(String message) {
        super(message);
    }
}
