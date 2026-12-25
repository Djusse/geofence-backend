package com.yowyob.geofence.domain.exception;

/**
 * Raised when a platform API key does not exist or does not belong to the calling platform.
 * Both cases share the same message so a caller cannot probe the existence of another
 * platform's keys.
 */
public class PlatformApiKeyNotFoundException extends RuntimeException {
    public PlatformApiKeyNotFoundException(String message) {
        super(message);
    }
}
