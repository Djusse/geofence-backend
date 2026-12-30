package com.yowyob.geofence.domain.exception;

/**
 * Levée quand le mode maintenance interdit l'accès à un utilisateur.
 *
 * @author Yowyob Geofence Team
 * @since 2026-12-26
 */
public class MaintenanceModeException extends RuntimeException {

    public MaintenanceModeException(String message) {
        super(message);
    }
}
