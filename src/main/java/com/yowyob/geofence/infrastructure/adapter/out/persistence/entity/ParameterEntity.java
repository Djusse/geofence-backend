package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.ParameterType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Base JPA entity for object parameters (joined inheritance per type table).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@Table(name = "object_parameters")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "parameter_type", discriminatorType = DiscriminatorType.STRING)
public abstract class ParameterEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "object_id", nullable = false)
    private UUID objectId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "last_value", nullable = false, columnDefinition = "CLOB")
    private String lastValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "parameter_type", nullable = false, insertable = false, updatable = false)
    private ParameterType parameterType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ParameterEntity() {
    }

    protected ParameterEntity(
            UUID id,
            UUID objectId,
            String name,
            String lastValue,
            ParameterType parameterType,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.objectId = objectId;
        this.name = name;
        this.lastValue = lastValue;
        this.parameterType = parameterType;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getObjectId() {
        return objectId;
    }

    public void setObjectId(UUID objectId) {
        this.objectId = objectId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLastValue() {
        return lastValue;
    }

    public void setLastValue(String lastValue) {
        this.lastValue = lastValue;
    }

    public ParameterType getParameterType() {
        return parameterType;
    }

    public void setParameterType(ParameterType parameterType) {
        this.parameterType = parameterType;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
