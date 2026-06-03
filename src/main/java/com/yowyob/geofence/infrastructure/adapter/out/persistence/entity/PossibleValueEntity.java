package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for a STRING parameter possible value.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Entity
@Table(name = "possible_values")
public class PossibleValueEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "string_parameter_id", nullable = false)
    private UUID stringParameterId;

    @Column(name = "string_value", nullable = false, length = 100)
    private String value;

    @Column(name = "value_normalized", nullable = false, length = 100)
    private String valueNormalized;

    @Column(name = "triggers_alert", nullable = false)
    private boolean triggersAlert;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public PossibleValueEntity() {
    }

    public PossibleValueEntity(
            UUID id,
            UUID stringParameterId,
            String value,
            String valueNormalized,
            boolean triggersAlert,
            Instant createdAt
    ) {
        this.id = id;
        this.stringParameterId = stringParameterId;
        this.value = value;
        this.valueNormalized = valueNormalized;
        this.triggersAlert = triggersAlert;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getStringParameterId() {
        return stringParameterId;
    }

    public void setStringParameterId(UUID stringParameterId) {
        this.stringParameterId = stringParameterId;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getValueNormalized() {
        return valueNormalized;
    }

    public void setValueNormalized(String valueNormalized) {
        this.valueNormalized = valueNormalized;
    }

    public boolean isTriggersAlert() {
        return triggersAlert;
    }

    public void setTriggersAlert(boolean triggersAlert) {
        this.triggersAlert = triggersAlert;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
