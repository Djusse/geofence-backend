package com.yowyob.geofence.domain.exception;

/**
 * Raised when an object already holds the maximum number of images.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public class ImageLimitExceededException extends RuntimeException {
    public ImageLimitExceededException(String message) {
        super(message);
    }
}
