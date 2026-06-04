package com.yowyob.geofence.domain.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeviceTest {

    @Test
    void shouldCreateDeviceWithDefaultValues() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "GPS Module");

        assertThat(device.id()).isNotNull();
        assertThat(device.object_id()).isEqualTo(object_id);
        assertThat(device.name()).isEqualTo("GPS Module");
        assertThat(device.isActive()).isTrue();
        assertThat(device.created_at()).isNotNull();
        assertThat(device.updated_at()).isNotNull();
    }

    @Test
    void shouldThrowWhenNameIsInvalid() {
        assertThatThrownBy(() -> Device.create(UUID.randomUUID(), ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Device name cannot be null or empty");
    }

    @Test
    void shouldUpdateNameAndToggleActive() {
        Device device = Device.create(UUID.randomUUID(), "D1");
        device.updateName("D2");
        assertThat(device.name()).isEqualTo("D2");
        device.deactivate();
        assertThat(device.isActive()).isFalse();
        device.activate();
        assertThat(device.isActive()).isTrue();
    }
}
