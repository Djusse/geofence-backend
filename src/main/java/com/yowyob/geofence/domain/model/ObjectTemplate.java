package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Reusable object parameter blueprint for a platform.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class ObjectTemplate {
    private final UUID id;
    private final UUID platform_id;
    private String name;
    private String description;
    private String parameter_types_json;
    private final Instant created_at;
    private Instant updated_at;

    public ObjectTemplate(
            UUID id,
            UUID platform_id,
            String name,
            String description,
            String parameter_types_json,
            Instant created_at,
            Instant updated_at
    ) {
        this.id = id;
        this.platform_id = platform_id;
        this.name = name;
        this.description = description;
        this.parameter_types_json = parameter_types_json;
        this.created_at = created_at;
        this.updated_at = updated_at;
    }

    public static ObjectTemplate create(UUID platform_id, String name, String description, String parameter_types_json) {
        Instant now = Instant.now();
        return new ObjectTemplate(UUID.randomUUID(), platform_id, name, description, parameter_types_json, now, now);
    }

    public UUID id() { return id; }
    public UUID platform_id() { return platform_id; }
    public String name() { return name; }
    public String description() { return description; }
    public String parameter_types_json() { return parameter_types_json; }
    public Instant created_at() { return created_at; }
    public Instant updated_at() { return updated_at; }

    public void update(String name, String description, String parameter_types_json) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
        if (description != null) {
            this.description = description;
        }
        if (parameter_types_json != null && !parameter_types_json.isBlank()) {
            this.parameter_types_json = parameter_types_json;
        }
        this.updated_at = Instant.now();
    }
}
