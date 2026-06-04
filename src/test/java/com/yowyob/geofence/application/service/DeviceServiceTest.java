package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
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
import static org.mockito.Mockito.when;

/**
 * Exhaustive unit tests for {@link DeviceService}.
 */
class DeviceServiceTest {

    private PlatformObjectPersistencePort object_persistence;
    private DevicePersistencePort device_persistence;
    private DeviceService service;

    private UUID platform_id;
    private UUID object_id;
    private PlatformObject active_object;

    @BeforeEach
    void setUp() {
        object_persistence = mock(PlatformObjectPersistencePort.class);
        device_persistence = mock(DevicePersistencePort.class);
        service = new DeviceService(object_persistence, device_persistence);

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

        Device device = service.registerDevice(platform_id, object_id, "GPS");

        assertThat(device.name()).isEqualTo("GPS");
        assertThat(device.object_id()).isEqualTo(object_id);
        assertThat(device.isActive()).isTrue();
    }

    @Test
    void shouldThrowWhenObjectNotFoundOnRegister() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registerDevice(platform_id, object_id, "GPS"))
                .isInstanceOf(PlatformObjectNotFoundException.class);
    }

    @Test
    void shouldThrowWhenObjectOnWrongPlatformOnRegister() {
        PlatformObject other = PlatformObject.create(UUID.randomUUID(), "Obj", UUID.randomUUID());
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.registerDevice(platform_id, object_id, "GPS"))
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

        assertThatThrownBy(() -> service.registerDevice(platform_id, object_id, "GPS"))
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
}
