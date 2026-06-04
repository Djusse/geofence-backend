package com.yowyob.geofence.domain.exception;

/**
 * Raised when an uploaded file is not an accepted image type.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public class UnsupportedImageTypeException extends RuntimeException {
    public UnsupportedImageTypeException(String message) {
        super(message);
    }
}
