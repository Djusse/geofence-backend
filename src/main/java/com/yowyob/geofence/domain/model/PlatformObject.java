package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a tracked object registered on a platform.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class PlatformObject {
    private final UUID id;
    private final UUID platform_id;
    private String name;
    private final UUID external_identifier;
    private String description;
    private String object_type;
    private boolean active;
    private final Instant created_at;
    private Instant updated_at;
    private String external_user_id;

    public PlatformObject(
            UUID id,
            UUID platform_id,
            String name,
            UUID external_identifier,
            boolean active,
            Instant created_at,
            Instant updated_at
    ) {
        this(id, platform_id, name, external_identifier, active, created_at, updated_at, null, null, null);
    }

    public PlatformObject(
            UUID id,
            UUID platform_id,
            String name,
            UUID external_identifier,
            boolean active,
            Instant created_at,
            Instant updated_at,
            String description,
            String object_type
    ) {
        this(id, platform_id, name, external_identifier, active, created_at, updated_at, description, object_type, null);
    }

    public PlatformObject(
            UUID id,
            UUID platform_id,
            String name,
            UUID external_identifier,
            boolean active,
            Instant created_at,
            Instant updated_at,
            String description,
            String object_type,
            String external_user_id
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Object ID cannot be null");
        }
        if (platform_id == null) {
            throw new IllegalArgumentException("Platform ID cannot be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Object name cannot be null or empty");
        }
        if (external_identifier == null) {
            throw new IllegalArgumentException("External identifier cannot be null");
        }
        this.id = id;
        this.platform_id = platform_id;
        this.name = name;
        this.external_identifier = external_identifier;
        this.description = description;
        this.object_type = object_type;
        this.active = active;
        this.created_at = created_at;
        this.updated_at = updated_at;
        this.external_user_id = external_user_id;
    }

    public static PlatformObject create(UUID platform_id, String name, UUID external_identifier) {
        return create(platform_id, name, external_identifier, null, null, null);
    }

    public static PlatformObject create(
            UUID platform_id,
            String name,
            UUID external_identifier,
            String description,
            String object_type
    ) {
        return create(platform_id, name, external_identifier, description, object_type, null);
    }

    public static PlatformObject create(
            UUID platform_id,
            String name,
            UUID external_identifier,
            String description,
            String object_type,
            String external_user_id
    ) {
        Instant now = Instant.now();
        return new PlatformObject(
                UUID.randomUUID(),
                platform_id,
                name,
                external_identifier,
                true,
                now,
                now,
                description,
                object_type,
                external_user_id
        );
    }

    public UUID id() {
        return id;
    }

    public UUID platform_id() {
        return platform_id;
    }

    public String name() {
        return name;
    }

    public UUID external_identifier() {
        return external_identifier;
    }

    public String description() {
        return description;
    }

    public String objectType() {
        return object_type;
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

    public String external_user_id() {
        return external_user_id;
    }

    public void updateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Object name cannot be null or empty");
        }
        this.name = name;
        this.updated_at = Instant.now();
    }

    public void updateDetails(String name, String description, String object_type) {
        if (name != null && !name.trim().isEmpty()) {
            this.name = name.trim();
        }
        if (description != null) {
            this.description = description;
        }
        if (object_type != null) {
            this.object_type = object_type;
        }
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
