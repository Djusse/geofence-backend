package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAdminUsersUseCase;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * SuperAdmin user lifecycle operations.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class AdminUserService implements ManageAdminUsersUseCase {

    private final UserPersistencePort user_persistence_port;

    public AdminUserService(UserPersistencePort user_persistence_port) {
        this.user_persistence_port = user_persistence_port;
    }

    @Override
    public List<UserAccount> listByRole(UserRole role) {
        return user_persistence_port.findAllByRole(role);
    }

    @Override
    public UserAccount suspendUser(UUID user_id, String reason) {
        UserAccount user = requireUser(user_id);
        user.suspend(reason);
        return user_persistence_port.save(user);
    }

    @Override
    public UserAccount reactivateUser(UUID user_id) {
        UserAccount user = requireUser(user_id);
        user.activate();
        return user_persistence_port.save(user);
    }

    private UserAccount requireUser(UUID user_id) {
        return user_persistence_port.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + user_id));
    }
}
