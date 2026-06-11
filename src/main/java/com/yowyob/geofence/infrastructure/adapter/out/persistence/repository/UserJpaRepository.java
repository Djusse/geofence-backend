package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.UserEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("SELECT COUNT(u) FROM UserEntity u WHERE u.role = :role AND u.active = true")
    long countByRoleAndActiveTrue(@Param("role") UserRole role);

    @Query("SELECT u FROM UserEntity u WHERE u.role = :role")
    List<UserEntity> findAllByRole(@Param("role") UserRole role);

    @Query("SELECT COUNT(u) FROM UserEntity u WHERE u.role = :role AND u.created_at >= :from AND u.created_at < :to")
    long countByRoleAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            @Param("role") UserRole role,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query("SELECT u FROM UserEntity u WHERE u.role = :role ORDER BY u.created_at DESC")
    List<UserEntity> findByRoleOrderByCreatedAtDesc(@Param("role") UserRole role, Pageable pageable);
}
