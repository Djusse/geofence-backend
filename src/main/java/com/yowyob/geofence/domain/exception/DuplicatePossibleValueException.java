package com.yowyob.geofence.domain.exception;

/**
 * Raised when a possible value (case-insensitive) already exists for a string parameter.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public class DuplicatePossibleValueException extends RuntimeException {
    public DuplicatePossibleValueException(String message) {
        super(message);
    }
}
