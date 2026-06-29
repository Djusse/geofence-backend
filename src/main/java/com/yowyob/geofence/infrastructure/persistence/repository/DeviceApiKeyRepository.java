package com.yowyob.geofence.infrastructure.persistence.repository;

import com.yowyob.geofence.infrastructure.persistence.entity.DeviceApiKeyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeviceApiKeyRepository extends JpaRepository<DeviceApiKeyEntity, UUID> {
    Optional<DeviceApiKeyEntity> findByApiKeyAndActiveTrue(String apiKey);
}
