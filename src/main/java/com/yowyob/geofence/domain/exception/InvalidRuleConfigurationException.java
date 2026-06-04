package com.yowyob.geofence.domain.exception;

/**
 * Raised when a parameter rule violates its validation constraints.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public class InvalidRuleConfigurationException extends RuntimeException {
    public InvalidRuleConfigurationException(String message) {
        super(message);
    }
}
