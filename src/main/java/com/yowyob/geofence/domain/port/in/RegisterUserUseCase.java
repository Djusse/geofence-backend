package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;

/**
 * Primary port for registering user accounts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface RegisterUserUseCase {

    /**
     * Registers a new user.
     *
     * @return created account
     */
    UserAccount register(
            String first_name,
            String last_name,
            String email,
            String username,
            String raw_password,
            UserRole role
    );
}
