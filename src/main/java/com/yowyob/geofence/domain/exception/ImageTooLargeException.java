package com.yowyob.geofence.domain.exception;

/**
 * Raised when an uploaded image exceeds the maximum allowed size.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public class ImageTooLargeException extends RuntimeException {
    public ImageTooLargeException(String message) {
        super(message);
    }
}
