package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.UUID;

/**
 * A single time window of a dynamic threshold rule, with its own [min, max] interval.
 * A slot may span midnight (start &gt; end).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public final class TimeSlot {

    private final UUID id;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final BigDecimal minThreshold;
    private final BigDecimal maxThreshold;
    private final boolean alertIfBelow;
    private final boolean alertIfAbove;

    public TimeSlot(
            UUID id,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal minThreshold,
            BigDecimal maxThreshold,
            boolean alertIfBelow,
            boolean alertIfAbove
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Time slot ID cannot be null");
        }
        if (startTime == null || endTime == null) {
            throw new InvalidRuleConfigurationException("start_time and end_time are required");
        }
        if (startTime.equals(endTime)) {
            throw new InvalidRuleConfigurationException("start_time and end_time cannot be equal");
        }
        SimpleThresholdRule.validate(minThreshold, maxThreshold, alertIfBelow, alertIfAbove);
        this.id = id;
        this.startTime = startTime;
        this.endTime = endTime;
        this.minThreshold = minThreshold;
        this.maxThreshold = maxThreshold;
        this.alertIfBelow = alertIfBelow;
        this.alertIfAbove = alertIfAbove;
    }

    public static TimeSlot create(
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal minThreshold,
            BigDecimal maxThreshold,
            boolean alertIfBelow,
            boolean alertIfAbove
    ) {
        return new TimeSlot(
                UUID.randomUUID(), startTime, endTime, minThreshold, maxThreshold, alertIfBelow, alertIfAbove
        );
    }

    /** True if this slot wraps past midnight (e.g. 22:00 -> 06:00). */
    public boolean wrapsMidnight() {
        return startTime.isAfter(endTime);
    }

    /**
     * Returns true if the two slots overlap. Midnight-spanning slots are handled by
     * treating each slot as the set of minutes it covers within a 24h cycle.
     */
    public boolean overlaps(TimeSlot other) {
        return minutesOverlap(other);
    }

    private boolean minutesOverlap(TimeSlot other) {
        boolean[] mine = coverage();
        boolean[] theirs = other.coverage();
        for (int i = 0; i < 1440; i++) {
            if (mine[i] && theirs[i]) {
                return true;
            }
        }
        return false;
    }

    private boolean[] coverage() {
        boolean[] minutes = new boolean[1440];
        int start = startTime.getHour() * 60 + startTime.getMinute();
        int end = endTime.getHour() * 60 + endTime.getMinute();
        if (!wrapsMidnight()) {
            for (int i = start; i < end; i++) {
                minutes[i] = true;
            }
        } else {
            for (int i = start; i < 1440; i++) {
                minutes[i] = true;
            }
            for (int i = 0; i < end; i++) {
                minutes[i] = true;
            }
        }
        return minutes;
    }

    public UUID id() {
        return id;
    }

    public LocalTime startTime() {
        return startTime;
    }

    public LocalTime endTime() {
        return endTime;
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
}
