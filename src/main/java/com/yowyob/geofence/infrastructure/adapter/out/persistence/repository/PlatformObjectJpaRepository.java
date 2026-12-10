package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PlatformObjectEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for platform objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface PlatformObjectJpaRepository extends JpaRepository<PlatformObjectEntity, UUID> {
    Optional<PlatformObjectEntity> findByPlatformIdAndExternalIdentifier(UUID platformId, UUID externalIdentifier);
    Optional<PlatformObjectEntity> findFirstByPlatformIdAndExternalUserId(UUID platformId, String externalUserId);
    List<PlatformObjectEntity> findAllByPlatformId(UUID platformId);
    long countByPlatformId(UUID platformId);
    long countByPlatformIdAndActive(UUID platformId, boolean active);
}
