package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.DeviceAlreadyAssociatedException;
import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.MobileConfigTokenPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Exhaustive unit tests for {@link DeviceService}.
 */
class DeviceServiceTest {

    private PlatformObjectPersistencePort object_persistence;
    private DevicePersistencePort device_persistence;
    private MobileConfigTokenPersistencePort mobile_config_token_persistence;
    private DeviceService service;

    private UUID platform_id;
    private UUID object_id;
    private PlatformObject active_object;

    @BeforeEach
    void setUp() {
        object_persistence = mock(PlatformObjectPersistencePort.class);
        device_persistence = mock(DevicePersistencePort.class);
        mobile_config_token_persistence = mock(MobileConfigTokenPersistencePort.class);
        service = new DeviceService(object_persistence, device_persistence, mobile_config_token_persistence);

        platform_id = UUID.randomUUID();
        object_id = UUID.randomUUID();
        active_object = new PlatformObject(
                object_id, platform_id, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
    }

    @Test
    void shouldRegisterDeviceSuccessfully() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        Device device = service.registerDevice(platform_id, object_id, "GPS", DeviceType.MOBILE_APP, 60);

        assertThat(device.name()).isEqualTo("GPS");
        assertThat(device.object_id()).isEqualTo(object_id);
        assertThat(device.isActive()).isTrue();
        assertThat(device.type()).isEqualTo(DeviceType.MOBILE_APP);
        assertThat(device.supportsQrCode()).isTrue();
        assertThat(device.transmission_interval_seconds()).isEqualTo(60);
    }

    @Test
    void shouldKeepHardwareSensorKindWhenProvided() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        Device device = service.registerDevice(
                platform_id, object_id, "Sonde", DeviceType.HARDWARE_SENSOR, 300
        );

        assertThat(device.type()).isEqualTo(DeviceType.HARDWARE_SENSOR);
        assertThat(device.supportsQrCode()).isFalse();
        assertThat(device.transmission_interval_seconds()).isEqualTo(300);
    }

    @Test
    void shouldFallBackOnDefaultKindAndIntervalWhenAbsent() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        Device device = service.registerDevice(platform_id, object_id, "GPS", null, null);

        assertThat(device.type()).isEqualTo(DeviceType.MOBILE_APP);
        assertThat(device.transmission_interval_seconds())
                .isEqualTo(Device.DEFAULT_TRANSMISSION_INTERVAL_SECONDS);
    }

    @Test
    void shouldRejectOutOfRangeTransmissionInterval() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));

        assertThatThrownBy(() ->
                service.registerDevice(platform_id, object_id, "GPS", DeviceType.MOBILE_APP, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Transmission interval must be between");

        assertThatThrownBy(() ->
                service.registerDevice(platform_id, object_id, "GPS", DeviceType.MOBILE_APP, 90_000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Transmission interval must be between");
    }

    @Test
    void shouldRejectSecondDeviceOnSameObject() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        // Seul un appareil ACTIF bloque l'enregistrement d'un second appareil.
        when(device_persistence.countByObjectIdAndActive(object_id, true)).thenReturn(1L);

        assertThatThrownBy(() ->
                service.registerDevice(platform_id, object_id, "GPS", DeviceType.MOBILE_APP, 30))
                .isInstanceOf(DeviceAlreadyAssociatedException.class)
                .hasMessageContaining("exactly one active device");
    }

    @Test
    void shouldThrowWhenObjectNotFoundOnRegister() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.registerDevice(platform_id, object_id, "GPS", DeviceType.MOBILE_APP, 30))
                .isInstanceOf(PlatformObjectNotFoundException.class);
    }

    @Test
    void shouldThrowWhenObjectOnWrongPlatformOnRegister() {
        PlatformObject other = PlatformObject.create(UUID.randomUUID(), "Obj", UUID.randomUUID());
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(other));

        assertThatThrownBy(() ->
                service.registerDevice(platform_id, object_id, "GPS", DeviceType.MOBILE_APP, 30))
                .isInstanceOf(PlatformObjectNotFoundException.class)
                .hasMessageContaining("does not belong to platform");
    }

    @Test
    void shouldThrowWhenObjectInactiveOnRegister() {
        PlatformObject inactive = new PlatformObject(
                object_id, platform_id, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        inactive.deactivate();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() ->
                service.registerDevice(platform_id, object_id, "GPS", DeviceType.MOBILE_APP, 30))
                .isInstanceOf(InactivePlatformObjectException.class);
    }

    @Test
    void shouldUpdateDeviceName() {
        UUID device_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Old");
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(device));
        when(device_persistence.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        Device updated = service.updateDevice(platform_id, object_id, device_id, "New");

        assertThat(updated.name()).isEqualTo("New");
    }

    @Test
    void shouldThrowWhenDeviceNotFoundOnUpdate() {
        UUID device_id = UUID.randomUUID();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateDevice(platform_id, object_id, device_id, "New"))
                .isInstanceOf(DeviceNotFoundException.class);
    }

    @Test
    void shouldThrowWhenDeviceBelongsToAnotherObject() {
        UUID device_id = UUID.randomUUID();
        Device device = Device.create(UUID.randomUUID(), "D");
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(device));

        assertThatThrownBy(() -> service.updateDevice(platform_id, object_id, device_id, "New"))
                .isInstanceOf(DeviceNotFoundException.class)
                .hasMessageContaining("does not belong to object");
    }

    @Test
    void shouldActivateAndDeactivateDevice() {
        UUID device_id = UUID.randomUUID();
        Device device = Device.create(object_id, "D");
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(device));
        when(device_persistence.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        Device deactivated = service.deactivateDevice(platform_id, object_id, device_id);
        assertThat(deactivated.isActive()).isFalse();

        Device activated = service.activateDevice(platform_id, object_id, device_id);
        assertThat(activated.isActive()).isTrue();
    }

    @Test
    void shouldGetDeviceWhenFound() {
        UUID device_id = UUID.randomUUID();
        Device device = Device.create(object_id, "D");
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(device));
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));

        Optional<Device> result = service.getDevice(platform_id, object_id, device_id);

        assertThat(result).contains(device);
    }

    @Test
    void shouldReturnEmptyWhenDeviceOnWrongObject() {
        UUID device_id = UUID.randomUUID();
        Device device = Device.create(UUID.randomUUID(), "D");
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(device));

        Optional<Device> result = service.getDevice(platform_id, object_id, device_id);

        assertThat(result).isEmpty();
    }

    @Test
    void shouldListDevicesForObject() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        Device device = Device.create(object_id, "D");
        when(device_persistence.findAllByObjectId(object_id)).thenReturn(List.of(device));

        List<Device> result = service.listDevices(platform_id, object_id);

        assertThat(result).hasSize(1);
    }

    @Test
    void shouldThrowWhenListingDevicesForUnknownObject() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listDevices(platform_id, object_id))
                .isInstanceOf(PlatformObjectNotFoundException.class);
    }

    @Test
    void shouldRevokeMobileConfigTokensWhenRegeneratingApiKey() {
        UUID device_id = UUID.randomUUID();
        Device device = Device.create(object_id, "D", DeviceType.MOBILE_APP, 60);
        String previous_key = device.api_key();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(currentDevice(device_id, device)));
        when(device_persistence.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        Device saved = service.regenerateApiKey(platform_id, object_id, device_id);

        // L8: the new key must differ from the previous one...
        assertThat(saved.api_key()).isNotEqualTo(previous_key);
        // ...and every token that still resolves the old key must be revoked.
        verify(mobile_config_token_persistence).revokeAllByDeviceId(device_id);
    }

    @Test
    void shouldNotTouchMobileConfigTokensOnNameUpdate() {
        UUID device_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Old", DeviceType.MOBILE_APP, 60);
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(currentDevice(device_id, device)));
        when(device_persistence.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        service.updateDevice(platform_id, object_id, device_id, "New");

        verify(mobile_config_token_persistence, never()).revokeAllByDeviceId(any());
    }

    /**
     * {@code Device.create} mints a brand-new identifier; the service looks the
     * device up by the identifier the caller supplied, so the stub must return a
     * row carrying that same identifier.
     */
    private static Device currentDevice(UUID device_id, Device template) {
        return new Device(
                device_id,
                template.object_id(),
                template.name(),
                template.api_key(),
                template.type(),
                template.transmission_interval_seconds(),
                template.isActive(),
                template.created_at(),
                template.updated_at()
        );
    }
}
