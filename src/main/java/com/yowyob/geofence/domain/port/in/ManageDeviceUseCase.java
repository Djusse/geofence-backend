package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;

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
    /**
     * Registers the single device carried by an object.
     *
     * @param type kind of device ({@code mobile_app} or {@code hardware_sensor});
     *             may be {@code null} to fall back on the default kind.
     * @param transmission_interval_seconds interval between two measurement
     *             batches, in seconds (L6: mandatory, always carried by the QR
     *             payload). When {@code null}, the documented default
     *             {@code Device.DEFAULT_TRANSMISSION_INTERVAL_SECONDS} is used by
     *             internal callers (template instantiation, V1 object creation).
     */
    Device registerDevice(
            UUID platform_id,
            UUID object_id,
            String name,
            DeviceType type,
            Integer transmission_interval_seconds
    );
    Device updateDevice(UUID platform_id, UUID object_id, UUID device_id, String name);
    Device activateDevice(UUID platform_id, UUID object_id, UUID device_id);
    Device deactivateDevice(UUID platform_id, UUID object_id, UUID device_id);
    Optional<Device> getDevice(UUID platform_id, UUID object_id, UUID device_id);
    List<Device> listDevices(UUID platform_id, UUID object_id);
}
