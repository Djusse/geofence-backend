package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for a numeric simple threshold rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Entity
@Table(name = "simple_threshold_rules")
public class SimpleThresholdRuleEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "numeric_parameter_id", nullable = false, unique = true)
    private UUID numericParameterId;

    @Column(name = "min_threshold")
    private BigDecimal minThreshold;

    @Column(name = "max_threshold")
    private BigDecimal maxThreshold;

    @Column(name = "alert_if_below", nullable = false)
    private boolean alertIfBelow;

    @Column(name = "alert_if_above", nullable = false)
    private boolean alertIfAbove;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public SimpleThresholdRuleEntity() {
    }

    public SimpleThresholdRuleEntity(
            UUID id, UUID numericParameterId, BigDecimal minThreshold, BigDecimal maxThreshold,
            boolean alertIfBelow, boolean alertIfAbove, Instant createdAt, Instant updatedAt
    ) {
        this.id = id;
        this.numericParameterId = numericParameterId;
        this.minThreshold = minThreshold;
        this.maxThreshold = maxThreshold;
        this.alertIfBelow = alertIfBelow;
        this.alertIfAbove = alertIfAbove;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getNumericParameterId() { return numericParameterId; }
    public void setNumericParameterId(UUID numericParameterId) { this.numericParameterId = numericParameterId; }
    public BigDecimal getMinThreshold() { return minThreshold; }
    public void setMinThreshold(BigDecimal minThreshold) { this.minThreshold = minThreshold; }
    public BigDecimal getMaxThreshold() { return maxThreshold; }
    public void setMaxThreshold(BigDecimal maxThreshold) { this.maxThreshold = maxThreshold; }
    public boolean isAlertIfBelow() { return alertIfBelow; }
    public void setAlertIfBelow(boolean alertIfBelow) { this.alertIfBelow = alertIfBelow; }
    public boolean isAlertIfAbove() { return alertIfAbove; }
    public void setAlertIfAbove(boolean alertIfAbove) { this.alertIfAbove = alertIfAbove; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
