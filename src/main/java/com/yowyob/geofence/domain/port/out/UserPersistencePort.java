package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Secondary port for user persistence operations.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface UserPersistencePort {

    UserAccount save(UserAccount user_account);

    Optional<UserAccount> findById(UUID user_id);

    Optional<UserAccount> findByEmail(String email);

    Optional<UserAccount> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    long countActiveByRole(UserRole role);

    List<UserAccount> findAllByRole(UserRole role);

    void deleteById(UUID user_id);
}
