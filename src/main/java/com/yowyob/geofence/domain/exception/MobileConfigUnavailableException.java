package com.yowyob.geofence.domain.exception;

/**
 * Thrown when a token is valid but its device cannot be paired right now (L8).
 *
 * <p>Typical causes: the device was deactivated, or its kind is
 * {@code hardware_sensor} and therefore never paired with a QR code
 * (décision A8). Mapped to {@code 409 Conflict}: the request is well formed and
 * the token exists, but the current state of the device forbids resolution.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public class MobileConfigUnavailableException extends RuntimeException {
    public MobileConfigUnavailableException(String message) {
        super(message);
    }
}
