package com.yowyob.geofence.domain.exception;

/**
 * Thrown when a device cannot be found.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public class DeviceNotFoundException extends RuntimeException {
    public DeviceNotFoundException(String message) {
        super(message);
    }
}
