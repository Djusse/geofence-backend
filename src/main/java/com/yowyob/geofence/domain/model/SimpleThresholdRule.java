package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Simple threshold rule: a fixed [min, max] interval valid at all times.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public final class SimpleThresholdRule {

    private final UUID id;
    private final UUID numericParameterId;
    private final BigDecimal minThreshold;
    private final BigDecimal maxThreshold;
    private final boolean alertIfBelow;
    private final boolean alertIfAbove;
    private final Instant createdAt;
    private final Instant updatedAt;

    public SimpleThresholdRule(
            UUID id,
            UUID numericParameterId,
            BigDecimal minThreshold,
            BigDecimal maxThreshold,
            boolean alertIfBelow,
            boolean alertIfAbove,
            Instant createdAt,
            Instant updatedAt
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Rule ID cannot be null");
        }
        if (numericParameterId == null) {
            throw new IllegalArgumentException("Numeric parameter ID cannot be null");
        }
        validate(minThreshold, maxThreshold, alertIfBelow, alertIfAbove);
        this.id = id;
        this.numericParameterId = numericParameterId;
        this.minThreshold = minThreshold;
        this.maxThreshold = maxThreshold;
        this.alertIfBelow = alertIfBelow;
        this.alertIfAbove = alertIfAbove;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static SimpleThresholdRule create(
            UUID numericParameterId,
            BigDecimal minThreshold,
            BigDecimal maxThreshold,
            boolean alertIfBelow,
            boolean alertIfAbove
    ) {
        Instant now = Instant.now();
        return new SimpleThresholdRule(
                UUID.randomUUID(), numericParameterId, minThreshold, maxThreshold,
                alertIfBelow, alertIfAbove, now, now
        );
    }

    static void validate(BigDecimal min, BigDecimal max, boolean alertIfBelow, boolean alertIfAbove) {
        if (!alertIfBelow && !alertIfAbove) {
            throw new InvalidRuleConfigurationException("At least one alert toggle must be enabled");
        }
        if (alertIfBelow && min == null) {
            throw new InvalidRuleConfigurationException("min_threshold is required when alert_if_below is enabled");
        }
        if (alertIfAbove && max == null) {
            throw new InvalidRuleConfigurationException("max_threshold is required when alert_if_above is enabled");
        }
        if (min != null && max != null && min.compareTo(max) >= 0) {
            throw new InvalidRuleConfigurationException("min_threshold must be strictly less than max_threshold");
        }
    }

    public UUID id() {
        return id;
    }

    public UUID numericParameterId() {
        return numericParameterId;
    }

    public BigDecimal minThreshold() {
        return minThreshold;
    }

    public BigDecimal maxThreshold() {
        return maxThreshold;
    }

    public boolean alertIfBelow() {
        return alertIfBelow;
    }

    public boolean alertIfAbove() {
        return alertIfAbove;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
