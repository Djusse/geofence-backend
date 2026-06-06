package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import com.yowyob.geofence.domain.port.in.RegenerateDeviceApiKeyUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service for device management on platform objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Service
public class DeviceService implements ManageDeviceUseCase, RegenerateDeviceApiKeyUseCase {

    private final PlatformObjectPersistencePort object_persistence_port;
    private final DevicePersistencePort device_persistence_port;

    public DeviceService(
            PlatformObjectPersistencePort object_persistence_port,
            DevicePersistencePort device_persistence_port
    ) {
        this.object_persistence_port = object_persistence_port;
        this.device_persistence_port = device_persistence_port;
    }

    @Override
    public Device registerDevice(UUID platform_id, UUID object_id, String name) {
        PlatformObject object = requireActiveObjectOnPlatform(platform_id, object_id);
        Device device = Device.create(object.id(), name);
        return device_persistence_port.save(device);
    }

    @Override
    public Device updateDevice(UUID platform_id, UUID object_id, UUID device_id, String name) {
        Device device = requireDeviceOnObject(platform_id, object_id, device_id);
        device.updateName(name);
        return device_persistence_port.save(device);
    }

    @Override
    public Device activateDevice(UUID platform_id, UUID object_id, UUID device_id) {
        Device device = requireDeviceOnObject(platform_id, object_id, device_id);
        device.activate();
        return device_persistence_port.save(device);
    }

    @Override
    public Device deactivateDevice(UUID platform_id, UUID object_id, UUID device_id) {
        Device device = requireDeviceOnObject(platform_id, object_id, device_id);
        device.deactivate();
        return device_persistence_port.save(device);
    }

    @Override
    public Optional<Device> getDevice(UUID platform_id, UUID object_id, UUID device_id) {
        return device_persistence_port.findById(device_id)
                .filter(device -> device.object_id().equals(object_id))
                .filter(device -> objectBelongsToPlatform(platform_id, object_id));
    }

    @Override
    public List<Device> listDevices(UUID platform_id, UUID object_id) {
        requireObjectOnPlatform(platform_id, object_id);
        return device_persistence_port.findAllByObjectId(object_id);
    }

    @Override
    public Device regenerateApiKey(UUID platform_id, UUID object_id, UUID device_id) {
        Device device = requireDeviceOnObject(platform_id, object_id, device_id);
        device.regenerateApiKey();
        return device_persistence_port.save(device);
    }

    private PlatformObject requireObjectOnPlatform(UUID platform_id, UUID object_id) {
        PlatformObject object = object_persistence_port.findById(object_id)
                .orElseThrow(() -> new PlatformObjectNotFoundException("Object not found: " + object_id));
        if (!object.platform_id().equals(platform_id)) {
            throw new PlatformObjectNotFoundException(
                    "Object " + object_id + " does not belong to platform " + platform_id
            );
        }
        return object;
    }

    private PlatformObject requireActiveObjectOnPlatform(UUID platform_id, UUID object_id) {
        PlatformObject object = requireObjectOnPlatform(platform_id, object_id);
        if (!object.isActive()) {
            throw new InactivePlatformObjectException("Object is inactive: " + object_id);
        }
        return object;
    }

    private Device requireDeviceOnObject(UUID platform_id, UUID object_id, UUID device_id) {
        Device device = device_persistence_port.findById(device_id)
                .orElseThrow(() -> new DeviceNotFoundException("Device not found: " + device_id));
        if (!device.object_id().equals(object_id)) {
            throw new DeviceNotFoundException(
                    "Device " + device_id + " does not belong to object " + object_id
            );
        }
        requireObjectOnPlatform(platform_id, object_id);
        return device;
    }

    private boolean objectBelongsToPlatform(UUID platform_id, UUID object_id) {
        return object_persistence_port.findById(object_id)
                .map(obj -> obj.platform_id().equals(platform_id))
                .orElse(false);
    }
}
