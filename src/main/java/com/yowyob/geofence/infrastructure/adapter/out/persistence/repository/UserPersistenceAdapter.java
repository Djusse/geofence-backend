package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.UserPersistenceMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter implementing user secondary port.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class UserPersistenceAdapter implements UserPersistencePort {

    private final UserJpaRepository user_jpa_repository;

    public UserPersistenceAdapter(UserJpaRepository user_jpa_repository) {
        this.user_jpa_repository = user_jpa_repository;
    }

    @Override
    public UserAccount save(UserAccount user_account) {
        return UserPersistenceMapper.toDomain(
                user_jpa_repository.save(UserPersistenceMapper.toEntity(user_account))
        );
    }

    @Override
    public Optional<UserAccount> findById(UUID user_id) {
        return user_jpa_repository.findById(user_id).map(UserPersistenceMapper::toDomain);
    }

    @Override
    public Optional<UserAccount> findByEmail(String email) {
        return user_jpa_repository.findByEmail(email).map(UserPersistenceMapper::toDomain);
    }

    @Override
    public Optional<UserAccount> findByUsername(String username) {
        return user_jpa_repository.findByUsername(username).map(UserPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return user_jpa_repository.existsByEmail(email);
    }

    @Override
    public boolean existsByUsername(String username) {
        return user_jpa_repository.existsByUsername(username);
    }

    @Override
    public long countActiveByRole(UserRole role) {
        return user_jpa_repository.countByRoleAndActiveTrue(role);
    }

    @Override
    public List<UserAccount> findAllByRole(UserRole role) {
        return user_jpa_repository.findAllByRole(role).stream()
                .map(UserPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByRoleCreatedBetween(UserRole role, Instant from, Instant to) {
        return user_jpa_repository.countByRoleAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(role, from, to);
    }

    @Override
    public List<UserAccount> findRecentByRole(UserRole role, int limit) {
        return user_jpa_repository.findByRoleOrderByCreatedAtDesc(role, PageRequest.of(0, limit)).stream()
                .map(UserPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(UUID user_id) {
        user_jpa_repository.deleteById(user_id);
    }
}
