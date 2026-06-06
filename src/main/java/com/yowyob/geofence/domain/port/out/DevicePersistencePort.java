package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.Device;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for device persistence operations.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface DevicePersistencePort {
    Device save(Device device);
    Optional<Device> findById(UUID id);
    Optional<Device> findByApiKey(String api_key);
    List<Device> findAllByObjectId(UUID object_id);
    long countByObjectId(UUID object_id);
    long countByObjectIdAndActive(UUID object_id, boolean active);
}
