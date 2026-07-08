package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.UserAccount;

import java.util.List;
import java.util.UUID;

/**
 * SuperAdmin operations on user accounts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface ManageAdminUsersUseCase {

    List<UserAccount> listByRole(com.yowyob.geofence.domain.model.UserRole role);

    UserAccount suspendUser(UUID user_id, String reason);

    UserAccount reactivateUser(UUID user_id);
}
