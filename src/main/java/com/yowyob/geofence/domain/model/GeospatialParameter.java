package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Geospatial parameter attached to a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class GeospatialParameter extends ObjectParameter {

    public GeospatialParameter(
            UUID id,
            UUID object_id,
            String name,
            String last_value,
            Instant created_at,
            Instant updated_at
    ) {
        super(id, object_id, name, last_value, ParameterType.GEOSPATIAL, created_at, updated_at);
    }

    public static GeospatialParameter create(UUID object_id, String name, String last_value) {
        Instant now = Instant.now();
        return new GeospatialParameter(UUID.randomUUID(), object_id, name, last_value, now, now);
    }
}
