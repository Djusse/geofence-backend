package com.yowyob.geofence.domain.exception;

/**
 * Raised when a second device is registered on an object that already carries one.
 *
 * <p>Business rule (decision A6 of the device-manager plan): a monitored object is
 * bound to exactly one and only one device. The database enforces it through the
 * {@code uq_devices_one_per_object} unique index; this exception surfaces a clear,
 * actionable 409 to the caller instead of a raw constraint violation.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-26
 */
public class DeviceAlreadyAssociatedException extends RuntimeException {
    public DeviceAlreadyAssociatedException(String message) {
        super(message);
    }
}
