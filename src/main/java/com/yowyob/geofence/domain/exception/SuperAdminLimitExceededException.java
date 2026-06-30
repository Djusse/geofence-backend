package com.yowyob.geofence.domain.exception;

/**
 * Raised when super admin creation exceeds configured capacity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class SuperAdminLimitExceededException extends RuntimeException {

    public SuperAdminLimitExceededException(String message) {
        super(message);
    }
}
