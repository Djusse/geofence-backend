package com.yowyob.geofence.domain.model;

import java.time.Instant;

/**
 * Webhook configuration for platform event notifications.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class Webhook {
    private final String url;
    private final String secret;
    private final boolean active;
    private final Instant created_at;

    public Webhook(String url, String secret, boolean active, Instant created_at) {
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalArgumentException("Webhook URL cannot be null or empty");
        }
        this.url = url;
        this.secret = secret;
        this.active = active;
        this.created_at = created_at;
    }

    public String url() {
        return url;
    }

    public String secret() {
        return secret;
    }

    public boolean isActive() {
        return active;
    }

    public Instant created_at() {
        return created_at;
    }
}
