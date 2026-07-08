package com.yowyob.geofence.domain.exception;

/**
 * Raised when a rule operation targets a parameter of the wrong type
 * (e.g. configuring possible values on a numeric parameter).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public class ParameterTypeMismatchException extends RuntimeException {
    public ParameterTypeMismatchException(String message) {
        super(message);
    }
}
