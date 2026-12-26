package com.yowyob.geofence.application.service.devicemanager;

import com.yowyob.geofence.domain.exception.DeviceManagerException;
import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.DeviceModel;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDevice;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** Links a sensor to a customer's object with the activation code found on its box. */
@Service
public class DeviceActivationService {

    /** Prefix read by the interface to show the current code. */
    public static final String DEVICE_NAME_PREFIX = "Boîtier — ";

    // No 0/O, 1/I/L: the code is read from a label and typed by hand.
    private static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();
    /** A first value shows up quickly, without importing the sensor's past. */
    private static final Duration INITIAL_HISTORY = Duration.ofHours(1);

    private final DeviceManagerPersistencePort persistence;
    private final ManageDeviceUseCase devices;
    private final DevicePersistencePort device_persistence;
    private final DeviceParameterProvisioner provisioner;

    public DeviceActivationService(
            DeviceManagerPersistencePort persistence,
            ManageDeviceUseCase devices,
            DevicePersistencePort device_persistence,
            DeviceParameterProvisioner provisioner
    ) {
        this.persistence = persistence;
        this.devices = devices;
        this.device_persistence = device_persistence;
        this.provisioner = provisioner;
    }

    /** @param skipped measures without parameter because of the plan limit */
    public record Activation(Device device, DeviceModel model, List<String> created, List<String> skipped) {
    }

    /** Sensor linked to an object, as its owner may see it. */
    public record LinkedSensor(ManagedDevice device, DeviceModel model, DeviceConnector connector) {
    }

    public static String newCode() {
        StringBuilder code = new StringBuilder("YF");
        for (int i = 0; i < 12; i++) {
            if (i % 4 == 0) {
                code.append('-');
            }
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }

    /** Accepts lower case, spaces and missing dashes. */
    static String normalize(String code) {
        String compact = code == null ? "" : code.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (compact.length() != 14) {
            return compact;
        }
        return compact.substring(0, 2) + "-" + compact.substring(2, 6) + "-" + compact.substring(6, 10)
                + "-" + compact.substring(10);
    }

    /** Fails with a clear message when the code cannot be used for that object ({@code null}: a new one). */
    public ManagedDevice check(String code, UUID object_id) {
        ManagedDevice sensor = persistence.findDeviceByCode(normalize(code))
                .orElseThrow(() -> DeviceManagerException.notFound("ACTIVATION_CODE_UNKNOWN",
                        "Code d'activation inconnu. Vérifiez le code inscrit sur le boîtier."));
        if (!sensor.enabled()) {
            throw DeviceManagerException.conflict("SENSOR_DISABLED", "Ce capteur est désactivé. Contactez le support.");
        }
        if (sensor.objectId() != null && !sensor.objectId().equals(object_id)) {
            throw alreadyUsed();
        }
        return sensor;
    }

    public Activation activate(UUID platform_id, UUID object_id, String code) {
        ManagedDevice sensor = check(code, object_id);
        DeviceModel model = persistence.findModel(sensor.modelId()).orElseThrow();
        DeviceConnector connector = persistence.findConnector(model.connectorId()).orElseThrow();
        Device device = devices.listDevices(platform_id, object_id).stream().findFirst()
                .orElseThrow(() -> new DeviceNotFoundException("Appareil introuvable."));

        Instant now = Instant.now();
        boolean newly_linked = sensor.objectId() == null;
        if (newly_linked) {
            // One sensor per object: the previous one goes back to stock.
            persistence.findDeviceByObject(object_id).ifPresent(old -> persistence.releaseDevice(old.id(), now));
            if (!persistence.claimDevice(sensor.id(), object_id, now, now.minus(INITIAL_HISTORY))) {
                throw alreadyUsed();
            }
            sensor = persistence.findDevice(sensor.id()).orElseThrow();
        }

        DeviceParameterProvisioner.Provision provision;
        Device saved;
        try {
            provision = provisioner.provision(platform_id, object_id, sensor, model);
            int interval = connector.mode() == DeviceConnector.Mode.PULL
                    ? Math.clamp(connector.pollIntervalSeconds(),
                            Device.MIN_TRANSMISSION_INTERVAL_SECONDS, Device.MAX_TRANSMISSION_INTERVAL_SECONDS)
                    : device.transmission_interval_seconds();
            saved = device_persistence.save(device.withSettings(
                    DeviceType.HARDWARE_SENSOR, interval, DEVICE_NAME_PREFIX + sensor.activationCode()));
        } catch (RuntimeException e) {
            if (newly_linked) {
                persistence.releaseDevice(sensor.id(), now);
            }
            throw e;
        }
        persistence.pollSoon(connector.id(), now);
        return new Activation(saved, model, provision.created(), provision.skipped());
    }

    /** Puts the object's sensor back in stock; its history stays with the object. */
    public void release(UUID object_id) {
        persistence.findDeviceByObject(object_id)
                .ifPresent(sensor -> persistence.releaseDevice(sensor.id(), Instant.now()));
    }

    public Optional<LinkedSensor> findLinked(UUID object_id) {
        return persistence.findDeviceByObject(object_id).flatMap(sensor ->
                persistence.findModel(sensor.modelId()).flatMap(model ->
                        persistence.findConnector(model.connectorId())
                                .map(connector -> new LinkedSensor(sensor, model, connector))));
    }

    /** Several missed readings in a row, and at least an hour: slow sensors are not "silent". */
    public static long silentAfterSeconds(int poll_interval_seconds) {
        return Math.max(3600L, 3L * poll_interval_seconds);
    }

    private static DeviceManagerException alreadyUsed() {
        return DeviceManagerException.conflict("SENSOR_ALREADY_LINKED", "Ce capteur est déjà associé à un autre objet.");
    }
}
