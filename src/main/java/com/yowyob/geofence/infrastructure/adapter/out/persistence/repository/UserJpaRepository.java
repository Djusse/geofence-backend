package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.UserEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA repository for {@link UserEntity}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface UserJpaRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    long countByRoleAndActiveTrue(UserRole role);

    List<UserEntity> findAllByRole(UserRole role);

    long countByRoleAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            UserRole role,
            Instant from,
            Instant to
    );

    List<UserEntity> findByRoleOrderByCreatedAtDesc(UserRole role, Pageable pageable);
}
