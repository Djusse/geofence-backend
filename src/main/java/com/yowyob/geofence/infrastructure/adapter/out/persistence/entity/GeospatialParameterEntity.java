package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.ParameterType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for geospatial parameters (dedicated table).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@Table(name = "geospatial_parameters")
@DiscriminatorValue("GEOSPATIAL")
public class GeospatialParameterEntity extends ParameterEntity {

    public GeospatialParameterEntity() {
    }

    public GeospatialParameterEntity(
            UUID id,
            UUID objectId,
            String name,
            String lastValue,
            Instant createdAt,
            Instant updatedAt
    ) {
        super(id, objectId, name, lastValue, ParameterType.GEOSPATIAL, createdAt, updatedAt);
    }
}
