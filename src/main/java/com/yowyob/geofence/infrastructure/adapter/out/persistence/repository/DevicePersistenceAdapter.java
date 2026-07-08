package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.DeviceEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.DevicePersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter for devices.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class DevicePersistenceAdapter implements DevicePersistencePort {

    private final DeviceJpaRepository device_jpa_repository;
    private final DevicePersistenceMapper device_persistence_mapper;

    public DevicePersistenceAdapter(
            DeviceJpaRepository device_jpa_repository,
            DevicePersistenceMapper device_persistence_mapper
    ) {
        this.device_jpa_repository = device_jpa_repository;
        this.device_persistence_mapper = device_persistence_mapper;
    }

    @Override
    public Device save(Device device) {
        DeviceEntity entity = device_persistence_mapper.toEntity(device);
        DeviceEntity saved = device_jpa_repository.save(entity);
        return device_persistence_mapper.toDomain(saved);
    }

    @Override
    public Optional<Device> findById(UUID id) {
        return device_jpa_repository.findById(id).map(device_persistence_mapper::toDomain);
    }

    @Override
    public Optional<Device> findByApiKey(String api_key) {
        return device_jpa_repository.findByApiKey(api_key).map(device_persistence_mapper::toDomain);
    }

    @Override
    public List<Device> findAllByObjectId(UUID object_id) {
        return device_jpa_repository.findAllByObjectId(object_id).stream()
                .map(device_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByObjectId(UUID object_id) {
        return device_jpa_repository.countByObjectId(object_id);
    }

    @Override
    public long countByObjectIdAndActive(UUID object_id, boolean active) {
        return device_jpa_repository.countByObjectIdAndActive(object_id, active);
    }
}
