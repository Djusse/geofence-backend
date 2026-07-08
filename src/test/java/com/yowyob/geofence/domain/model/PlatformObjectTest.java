package com.yowyob.geofence.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlatformObjectTest {

    @Test
    void shouldCreateObjectWithDefaultValues() {
        UUID platform_id = UUID.randomUUID();
        UUID external_id = UUID.randomUUID();
        PlatformObject object = PlatformObject.create(platform_id, "Sensor A", external_id);

        assertThat(object.id()).isNotNull();
        assertThat(object.platform_id()).isEqualTo(platform_id);
        assertThat(object.name()).isEqualTo("Sensor A");
        assertThat(object.external_identifier()).isEqualTo(external_id);
        assertThat(object.isActive()).isTrue();
        assertThat(object.created_at()).isNotNull();
        assertThat(object.updated_at()).isNotNull();
    }

    @Test
    void shouldThrowWhenNameIsInvalid() {
        UUID platform_id = UUID.randomUUID();
        UUID external_id = UUID.randomUUID();

        assertThatThrownBy(() -> PlatformObject.create(platform_id, "", external_id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Object name cannot be null or empty");

        assertThatThrownBy(() -> PlatformObject.create(platform_id, null, external_id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Object name cannot be null or empty");
    }

    @Test
    void shouldThrowWhenExternalIdentifierIsNull() {
        UUID platform_id = UUID.randomUUID();

        assertThatThrownBy(() -> new PlatformObject(
                UUID.randomUUID(), platform_id, "Name", null, true, Instant.now(), Instant.now()
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("External identifier cannot be null");
    }

    @Test
    void shouldUpdateNameAndTimestamps() {
        PlatformObject object = PlatformObject.create(UUID.randomUUID(), "Old", UUID.randomUUID());
        Instant before = object.updated_at();
        object.updateName("New");
        assertThat(object.name()).isEqualTo("New");
        assertThat(object.updated_at()).isAfterOrEqualTo(before);
    }

    @Test
    void shouldDeactivateAndActivate() {
        PlatformObject object = PlatformObject.create(UUID.randomUUID(), "Obj", UUID.randomUUID());
        object.deactivate();
        assertThat(object.isActive()).isFalse();
        object.activate();
        assertThat(object.isActive()).isTrue();
    }
}
