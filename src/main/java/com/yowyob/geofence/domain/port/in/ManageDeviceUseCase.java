package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Device;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Input port for device lifecycle management on a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface ManageDeviceUseCase {
    Device registerDevice(UUID platform_id, UUID object_id, String name);
    Device updateDevice(UUID platform_id, UUID object_id, UUID device_id, String name);
    Device activateDevice(UUID platform_id, UUID object_id, UUID device_id);
    Device deactivateDevice(UUID platform_id, UUID object_id, UUID device_id);
    Optional<Device> getDevice(UUID platform_id, UUID object_id, UUID device_id);
    List<Device> listDevices(UUID platform_id, UUID object_id);
}
