package com.yowyob.geofence.application.service;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @deprecated Settings are now persisted on the {@code Webhook} domain model
 * ({@code webhook_max_attempts} / {@code webhook_email_alert} columns on {@code platforms}).
 * This class is kept only for backward compatibility and should be removed in the next cleanup.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Deprecated(forRemoval = true)
@Component
public class V1WebhookExtendedSettings {

    public record Settings(int nombreTentativesMax, boolean alerteEmailApresEchec) {
        public static Settings defaults() {
            return new Settings(2, true);
        }
    }

    private final Map<UUID, Settings> settings_by_platform_id = new ConcurrentHashMap<>();

    public Settings get(UUID platform_id) {
        return settings_by_platform_id.getOrDefault(platform_id, Settings.defaults());
    }

    public Settings update(UUID platform_id, Integer max_attempts, Boolean email_alert) {
        Settings current = get(platform_id);
        Settings updated = new Settings(
                max_attempts != null ? max_attempts : current.nombreTentativesMax(),
                email_alert != null ? email_alert : current.alerteEmailApresEchec()
        );
        settings_by_platform_id.put(platform_id, updated);
        return updated;
    }
}
