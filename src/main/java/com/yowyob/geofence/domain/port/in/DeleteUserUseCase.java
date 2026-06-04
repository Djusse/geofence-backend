package com.yowyob.geofence.domain.port.in;

import java.util.UUID;

/**
 * Primary port for deleting user accounts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface DeleteUserUseCase {

    /**
     * Deletes an account by id.
     */
    void deleteAccount(UUID user_id);
}
