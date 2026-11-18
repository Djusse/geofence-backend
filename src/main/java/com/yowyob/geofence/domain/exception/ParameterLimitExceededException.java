package com.yowyob.geofence.domain.exception;

/**
 * Raised when an object already holds as many parameters as its subscription
 * allows. This is a business rule violation, not a server fault: it must map to
 * HTTP 409, not 500.
 *
 * <p>Before this type existed, the check threw a plain
 * {@link IllegalStateException}, which the global handler translated into
 * {@code INTERNAL_ERROR / 500}. Clients could not distinguish "subscription
 * quota reached" from an actual crash.
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-18
 */
public class ParameterLimitExceededException extends RuntimeException {

    public ParameterLimitExceededException(String message) {
        super(message);
    }
}
