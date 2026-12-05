package com.yowyob.geofence.domain.exception;

/**
 * Thrown when a mobile pairing token exists but is expired or revoked (L8).
 *
 * <p>Mapped to {@code 410 Gone}: the resource existed but is gone for good,
 * which tells the mobile app to ask the operator for a fresh QR code instead of
 * retrying (unlike {@code 404}, which may be a typo in the URL).</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public class MobileConfigTokenExpiredException extends RuntimeException {
    public MobileConfigTokenExpiredException(String message) {
        super(message);
    }
}
