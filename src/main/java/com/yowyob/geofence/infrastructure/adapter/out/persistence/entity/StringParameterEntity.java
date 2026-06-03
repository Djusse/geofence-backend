package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.ParameterType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for string parameters (dedicated table).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@Table(name = "string_parameters")
@DiscriminatorValue("STRING")
public class StringParameterEntity extends ParameterEntity {

    public StringParameterEntity() {
    }

    public StringParameterEntity(
            UUID id,
            UUID objectId,
            String name,
            String lastValue,
            Instant createdAt,
            Instant updatedAt
    ) {
        super(id, objectId, name, lastValue, ParameterType.STRING, createdAt, updatedAt);
    }
}
