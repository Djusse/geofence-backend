package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Base domain model for an object parameter with a JSON last value.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public abstract class ObjectParameter {
    private final UUID id;
    private final UUID object_id;
    private String name;
    private String last_value;
    private final ParameterType parameter_type;
    private final Instant created_at;
    private Instant updated_at;

    protected ObjectParameter(
            UUID id,
            UUID object_id,
            String name,
            String last_value,
            ParameterType parameter_type,
            Instant created_at,
            Instant updated_at
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Parameter ID cannot be null");
        }
        if (object_id == null) {
            throw new IllegalArgumentException("Object ID cannot be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Parameter name cannot be null or empty");
        }
        if (parameter_type == null) {
            throw new IllegalArgumentException("Parameter type cannot be null");
        }
        this.id = id;
        this.object_id = object_id;
        this.name = name;
        this.last_value = last_value;
        this.parameter_type = parameter_type;
        this.created_at = created_at;
        this.updated_at = updated_at;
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

    public String last_value() {
        return last_value;
    }

    public ParameterType parameter_type() {
        return parameter_type;
    }

    public Instant created_at() {
        return created_at;
    }

    public Instant updated_at() {
        return updated_at;
    }

    public void updateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Parameter name cannot be null or empty");
        }
        this.name = name;
        this.updated_at = Instant.now();
    }

    public void updateLastValue(String last_value) {
        if (last_value == null || last_value.trim().isEmpty()) {
            throw new IllegalArgumentException("Last value cannot be null or empty");
        }
        this.last_value = last_value;
        this.updated_at = Instant.now();
    }
}
