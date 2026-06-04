package com.yowyob.geofence.domain.exception;

/**
 * Raised when a requested parameter rule does not exist.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public class RuleNotFoundException extends RuntimeException {
    public RuleNotFoundException(String message) {
        super(message);
    }
}
