package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a Platform owned by a Developer.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class Platform {
    private final UUID id;
    private final UUID developer_id;
    private final String name;
    private String description;
    private boolean active;
    private final Instant created_at;
    private Instant updated_at;
    private Webhook webhook;

    public Platform(
            UUID id,
            UUID developer_id,
            String name,
            String description,
            boolean active,
            Instant created_at,
            Instant updated_at,
            Webhook webhook
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Platform ID cannot be null");
        }
        if (developer_id == null) {
            throw new IllegalArgumentException("Developer ID cannot be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Platform name cannot be null or empty");
        }
        this.id = id;
        this.developer_id = developer_id;
        this.name = name;
        this.description = description;
        this.active = active;
        this.created_at = created_at;
        this.updated_at = updated_at;
        this.webhook = webhook;
    }

    public static Platform create(UUID developer_id, String name, String description) {
        Instant now = Instant.now();
        return new Platform(
                UUID.randomUUID(),
                developer_id,
                name,
                description,
                true,
                now,
                now,
                null
        );
    }

    public UUID id() {
        return id;
    }

    public UUID developer_id() {
        return developer_id;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public Instant created_at() {
        return created_at;
    }

    public Instant updated_at() {
        return updated_at;
    }

    public Webhook webhook() {
        return webhook;
    }

    public void configureWebhook(Webhook webhook) {
        this.webhook = webhook;
        this.updated_at = Instant.now();
    }

    public void updateDetails(String description) {
        this.description = description;
        this.updated_at = Instant.now();
    }

    public void deactivate() {
        this.active = false;
        this.updated_at = Instant.now();
    }

    public void activate() {
        this.active = true;
        this.updated_at = Instant.now();
    }
}
