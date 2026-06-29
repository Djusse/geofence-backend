package com.yowyob.geofence.infrastructure.persistence.repository;

import com.yowyob.geofence.infrastructure.persistence.entity.PlatformApiKeyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlatformApiKeyRepository extends JpaRepository<PlatformApiKeyEntity, UUID> {
    Optional<PlatformApiKeyEntity> findByApiKeyAndActiveTrue(String apiKey);
}
