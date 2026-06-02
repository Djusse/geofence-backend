package com.yowyob.geofence.domain.port.in;

/**
 * Primary port for password reset.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface ResetPasswordUseCase {

    /**
     * Resets user password from username.
     */
    void resetPassword(String username, String new_raw_password);
}
