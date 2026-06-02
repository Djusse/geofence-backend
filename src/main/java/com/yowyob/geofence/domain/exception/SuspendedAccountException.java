package com.yowyob.geofence.domain.exception;

/**
 * Raised when an operation is attempted on a suspended account.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class SuspendedAccountException extends RuntimeException {

    public SuspendedAccountException(String message) {
        super(message);
    }
}
