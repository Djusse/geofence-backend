package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for a numeric dynamic threshold rule (owns its time slots).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Entity
@Table(name = "dynamic_threshold_rules")
public class DynamicThresholdRuleEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "numeric_parameter_id", nullable = false, unique = true)
    private UUID numericParameterId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "dynamic_rule_id", nullable = false)
    private List<TimeSlotEntity> timeSlots = new ArrayList<>();

    public DynamicThresholdRuleEntity() {
    }

    public DynamicThresholdRuleEntity(
            UUID id, UUID numericParameterId, Instant createdAt, Instant updatedAt, List<TimeSlotEntity> timeSlots
    ) {
        this.id = id;
        this.numericParameterId = numericParameterId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.timeSlots = timeSlots != null ? timeSlots : new ArrayList<>();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getNumericParameterId() { return numericParameterId; }
    public void setNumericParameterId(UUID numericParameterId) { this.numericParameterId = numericParameterId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public List<TimeSlotEntity> getTimeSlots() { return timeSlots; }
    public void setTimeSlots(List<TimeSlotEntity> timeSlots) { this.timeSlots = timeSlots; }
}
