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
    private final int nombreTentativesMax;
    private final boolean alerteEmailApresEchec;

    /**
     * Full constructor used by the persistence mapper and domain operations that
     * need to preserve or update the extended settings.
     */
    public Webhook(String url, String secret, boolean active, Instant created_at,
                   int nombreTentativesMax, boolean alerteEmailApresEchec) {
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalArgumentException("Webhook URL cannot be null or empty");
        }
        if (nombreTentativesMax < 1 || nombreTentativesMax > 10) {
            throw new IllegalArgumentException("nombreTentativesMax must be between 1 and 10");
        }
        this.url = url;
        this.secret = secret;
        this.active = active;
        this.created_at = created_at;
        this.nombreTentativesMax = nombreTentativesMax;
        this.alerteEmailApresEchec = alerteEmailApresEchec;
    }

    /**
     * Convenience constructor for new webhooks with sensible defaults
     * (3 attempts, email alert on failure enabled).
     */
    public Webhook(String url, String secret, boolean active, Instant created_at) {
        this(url, secret, active, created_at, 3, true);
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

    public int nombreTentativesMax() {
        return nombreTentativesMax;
    }

    public boolean alerteEmailApresEchec() {
        return alerteEmailApresEchec;
    }
}
