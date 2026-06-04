package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a device attached to a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class Device {
    private final UUID id;
    private final UUID object_id;
    private String name;
    private boolean active;
    private final Instant created_at;
    private Instant updated_at;

    public Device(
            UUID id,
            UUID object_id,
            String name,
            boolean active,
            Instant created_at,
            Instant updated_at
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Device ID cannot be null");
        }
        if (object_id == null) {
            throw new IllegalArgumentException("Object ID cannot be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Device name cannot be null or empty");
        }
        this.id = id;
        this.object_id = object_id;
        this.name = name;
        this.active = active;
        this.created_at = created_at;
        this.updated_at = updated_at;
    }

    public static Device create(UUID object_id, String name) {
        Instant now = Instant.now();
        return new Device(UUID.randomUUID(), object_id, name, true, now, now);
    }

    public UUID id() {
        return id;
    }

    public UUID object_id() {
        return object_id;
    }

    public String name() {
        return name;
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

    public void updateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Device name cannot be null or empty");
        }
        this.name = name;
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
