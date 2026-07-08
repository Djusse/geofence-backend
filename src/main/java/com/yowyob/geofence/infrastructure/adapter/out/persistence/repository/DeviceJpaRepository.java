package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.DeviceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for devices.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface DeviceJpaRepository extends JpaRepository<DeviceEntity, UUID> {
    List<DeviceEntity> findAllByObjectId(UUID objectId);
    Optional<DeviceEntity> findByApiKey(String apiKey);
    long countByObjectId(UUID objectId);
    long countByObjectIdAndActive(UUID objectId, boolean active);
}
