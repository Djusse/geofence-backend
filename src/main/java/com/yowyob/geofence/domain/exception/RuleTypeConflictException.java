package com.yowyob.geofence.domain.exception;

/**
 * Raised when a numeric parameter already has a different (exclusive) rule type configured.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public class RuleTypeConflictException extends RuntimeException {
    public RuleTypeConflictException(String message) {
        super(message);
    }
}
