package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.TrendType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for a numeric trend rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Entity
@Table(name = "trend_rules")
public class TrendRuleEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "numeric_parameter_id", nullable = false, unique = true)
    private UUID numericParameterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "trend_type", nullable = false, length = 20)
    private TrendType trendType;

    @Column(name = "percentage", nullable = false)
    private BigDecimal percentage;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public TrendRuleEntity() {
    }

    public TrendRuleEntity(
            UUID id, UUID numericParameterId, TrendType trendType, BigDecimal percentage,
            int durationMinutes, Instant createdAt, Instant updatedAt
    ) {
        this.id = id;
        this.numericParameterId = numericParameterId;
        this.trendType = trendType;
        this.percentage = percentage;
        this.durationMinutes = durationMinutes;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getNumericParameterId() { return numericParameterId; }
    public void setNumericParameterId(UUID numericParameterId) { this.numericParameterId = numericParameterId; }
    public TrendType getTrendType() { return trendType; }
    public void setTrendType(TrendType trendType) { this.trendType = trendType; }
    public BigDecimal getPercentage() { return percentage; }
    public void setPercentage(BigDecimal percentage) { this.percentage = percentage; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
