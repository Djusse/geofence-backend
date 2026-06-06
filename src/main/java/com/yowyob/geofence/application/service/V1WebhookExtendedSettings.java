package com.yowyob.geofence.application.service;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Extended webhook settings not yet stored on the core {@code Platform} model.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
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
