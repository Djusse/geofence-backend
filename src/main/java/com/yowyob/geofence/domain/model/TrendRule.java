package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Trend rule: detects an abnormal variation of X% over a sliding window of Y minutes.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public final class TrendRule {

    private final UUID id;
    private final UUID numericParameterId;
    private final TrendType trendType;
    private final BigDecimal percentage;
    private final int durationMinutes;
    private final Instant createdAt;
    private final Instant updatedAt;

    public TrendRule(
            UUID id,
            UUID numericParameterId,
            TrendType trendType,
            BigDecimal percentage,
            int durationMinutes,
            Instant createdAt,
            Instant updatedAt
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Rule ID cannot be null");
        }
        if (numericParameterId == null) {
            throw new IllegalArgumentException("Numeric parameter ID cannot be null");
        }
        if (trendType == null) {
            throw new InvalidRuleConfigurationException("trend_type is required");
        }
        if (percentage == null
                || percentage.compareTo(new BigDecimal("0.1")) < 0
                || percentage.compareTo(new BigDecimal("100")) > 0) {
            throw new InvalidRuleConfigurationException("percentage must be between 0.1 and 100");
        }
        if (durationMinutes < 1) {
            throw new InvalidRuleConfigurationException("duration_minutes must be at least 1");
        }
        this.id = id;
        this.numericParameterId = numericParameterId;
        this.trendType = trendType;
        this.percentage = percentage;
        this.durationMinutes = durationMinutes;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static TrendRule create(
            UUID numericParameterId,
            TrendType trendType,
            BigDecimal percentage,
            int durationMinutes
    ) {
        Instant now = Instant.now();
        return new TrendRule(
                UUID.randomUUID(), numericParameterId, trendType, percentage, durationMinutes, now, now
        );
    }

    public UUID id() {
        return id;
    }

    public UUID numericParameterId() {
        return numericParameterId;
    }

    public TrendType trendType() {
        return trendType;
    }

    public BigDecimal percentage() {
        return percentage;
    }

    public int durationMinutes() {
        return durationMinutes;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
