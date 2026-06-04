package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.UserAccount;

/**
 * Primary port for user login.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface LoginUseCase {

    /**
     * Authenticates a user by email and password.
     *
     * @return authenticated account
     */
    UserAccount login(String email, String raw_password);
}
