package com.yowyob.geofence.domain.exception;

/**
 * Thrown when a mobile pairing token cannot be resolved (L8).
 *
 * <p>The message stays deliberately vague: the endpoint is public, so it must
 * not help an attacker distinguish an unknown token from a deleted object.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public class MobileConfigTokenNotFoundException extends RuntimeException {
    public MobileConfigTokenNotFoundException(String message) {
        super(message);
    }
}
