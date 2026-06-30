package com.yowyob.geofence.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlatformTest {

    @Test
    void shouldCreatePlatformWithDefaultValues() {
        UUID developer_id = UUID.randomUUID();
        Platform platform = Platform.create(developer_id, "Test Platform", "A test platform description");

        assertThat(platform.id()).isNotNull();
        assertThat(platform.developer_id()).isEqualTo(developer_id);
        assertThat(platform.name()).isEqualTo("Test Platform");
        assertThat(platform.description()).isEqualTo("A test platform description");
        assertThat(platform.isActive()).isTrue();
        assertThat(platform.created_at()).isNotNull();
        assertThat(platform.updated_at()).isNotNull();
        assertThat(platform.webhook()).isNull();
    }

    @Test
    void shouldThrowExceptionWhenNameIsInvalid() {
        UUID developer_id = UUID.randomUUID();

        assertThatThrownBy(() -> Platform.create(developer_id, "", "desc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Platform name cannot be null or empty");

        assertThatThrownBy(() -> Platform.create(developer_id, null, "desc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Platform name cannot be null or empty");
    }

    @Test
    void shouldConfigureWebhook() {
        UUID developer_id = UUID.randomUUID();
        Platform platform = Platform.create(developer_id, "Test Platform", "desc");

        Webhook webhook = new Webhook("https://example.com/callback", "super-secret", true, Instant.now());
        platform.configureWebhook(webhook);

        assertThat(platform.webhook()).isNotNull();
        assertThat(platform.webhook().url()).isEqualTo("https://example.com/callback");
        assertThat(platform.webhook().secret()).isEqualTo("super-secret");
        assertThat(platform.webhook().isActive()).isTrue();
    }

    @Test
    void shouldDeactivateAndActivatePlatform() {
        UUID developer_id = UUID.randomUUID();
        Platform platform = Platform.create(developer_id, "Test Platform", "desc");

        assertThat(platform.isActive()).isTrue();
        platform.deactivate();
        assertThat(platform.isActive()).isFalse();
        platform.activate();
        assertThat(platform.isActive()).isTrue();
    }
}
