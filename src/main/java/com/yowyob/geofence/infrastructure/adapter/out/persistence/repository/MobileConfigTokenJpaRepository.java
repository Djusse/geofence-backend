package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.MobileConfigTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data repository for {@link MobileConfigTokenEntity} (L8).
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public interface MobileConfigTokenJpaRepository extends JpaRepository<MobileConfigTokenEntity, UUID> {

    Optional<MobileConfigTokenEntity> findByTokenHash(String tokenHash);

    List<MobileConfigTokenEntity> findAllByDeviceId(UUID deviceId);

    @Query("""
            SELECT token FROM MobileConfigTokenEntity token
            WHERE token.deviceId = :device_id
              AND token.revokedAt IS NULL
              AND token.expiresAt > :now
            ORDER BY token.createdAt DESC
            """)
    List<MobileConfigTokenEntity> findUsableByDeviceId(
            @Param("device_id") UUID deviceId,
            @Param("now") Instant now
    );

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE MobileConfigTokenEntity token
            SET token.revokedAt = :now
            WHERE token.deviceId = :device_id
              AND token.revokedAt IS NULL
            """)
    int revokeAllByDeviceId(@Param("device_id") UUID deviceId, @Param("now") Instant now);
}
