package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PlatformApiKeyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data repository for platform API keys.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface PlatformApiKeyJpaRepository extends JpaRepository<PlatformApiKeyEntity, UUID> {
    List<PlatformApiKeyEntity> findAllByPlatformId(UUID platformId);
    java.util.Optional<PlatformApiKeyEntity> findByApiKey(String apiKey);
}
