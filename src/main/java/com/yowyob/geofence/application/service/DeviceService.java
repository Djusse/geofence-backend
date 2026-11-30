package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.DeviceAlreadyAssociatedException;
import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import com.yowyob.geofence.domain.port.in.RegenerateDeviceApiKeyUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.MobileConfigTokenPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger LOGGER = LoggerFactory.getLogger(DeviceService.class);

    private final PlatformObjectPersistencePort object_persistence_port;
    private final DevicePersistencePort device_persistence_port;
    private final MobileConfigTokenPersistencePort mobile_config_token_persistence_port;

    public DeviceService(
            PlatformObjectPersistencePort object_persistence_port,
            DevicePersistencePort device_persistence_port,
            MobileConfigTokenPersistencePort mobile_config_token_persistence_port
    ) {
        this.object_persistence_port = object_persistence_port;
        this.device_persistence_port = device_persistence_port;
        this.mobile_config_token_persistence_port = mobile_config_token_persistence_port;
    }

    /**
     * Registers the single device carried by {@code object_id}.
     *
     * <p>Two business rules are enforced here (decisions A5 and A6 of the device
     * manager plan):</p>
     * <ul>
     *   <li>the kind must be one of {@code mobile_app} / {@code hardware_sensor};</li>
     *   <li>an object carries exactly one and only one device.</li>
     * </ul>
     */
    @Override
    public Device registerDevice(
            UUID platform_id,
            UUID object_id,
            String name,
            DeviceType type,
            Integer transmission_interval_seconds
    ) {
        PlatformObject object = requireActiveObjectOnPlatform(platform_id, object_id);

        DeviceType resolved_type = requireSupportedDeviceType(type);
        int resolved_interval = requireSupportedInterval(transmission_interval_seconds);

        if (device_persistence_port.countByObjectIdAndActive(object.id(), true) > 0L) {
            throw new DeviceAlreadyAssociatedException(
                    "Object " + object_id + " already carries an active device; an object holds exactly one active device."
            );
        }

        Device device = Device.create(object.id(), name, resolved_type, resolved_interval);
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

    /**
     * Rotates the device API key and revokes its pairing tokens.
     *
     * <p>L8: a pairing token resolves a payload that embeds the API key. Keeping
     * old tokens alive after a rotation would hand out the stale key, so every
     * live token of the device is invalidated in the same operation. Operators
     * must then print a fresh QR code.</p>
     */
    @Override
    public Device regenerateApiKey(UUID platform_id, UUID object_id, UUID device_id) {
        Device device = requireDeviceOnObject(platform_id, object_id, device_id);
        device.regenerateApiKey();
        Device saved = device_persistence_port.save(device);

        mobile_config_token_persistence_port.revokeAllByDeviceId(saved.id());
        LOGGER.info("Rotated API key of device {} and revoked its mobile config tokens", saved.id());

        return saved;
    }

    /**
     * Rejects an out-of-range interval before it reaches the persistence layer, so
     * the CHECK constraint of migration V22 is never the source of a 500.
     *
     * <p>L6: the interval is mandatory on the REST path. Internal callers
     * (template instantiation, V1 object creation) may pass {@code null} and get
     * the documented default.</p>
     */
    private int requireSupportedInterval(Integer transmission_interval_seconds) {
        if (transmission_interval_seconds == null) {
            return Device.DEFAULT_TRANSMISSION_INTERVAL_SECONDS;
        }
        if (transmission_interval_seconds < Device.MIN_TRANSMISSION_INTERVAL_SECONDS
                || transmission_interval_seconds > Device.MAX_TRANSMISSION_INTERVAL_SECONDS) {
            throw new IllegalArgumentException(
                    "Transmission interval must be between " + Device.MIN_TRANSMISSION_INTERVAL_SECONDS
                            + " and " + Device.MAX_TRANSMISSION_INTERVAL_SECONDS + " seconds, got "
                            + transmission_interval_seconds
            );
        }
        return transmission_interval_seconds;
    }

    /**
     * Rejects unknown device kinds before they reach the persistence layer, so the
     * CHECK constraint of migration V21 is never the source of a 500.
     */
    private DeviceType requireSupportedDeviceType(DeviceType type) {
        if (type == null) {
            return DeviceType.defaultType();
        }
        return type;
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
