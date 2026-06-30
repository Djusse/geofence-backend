package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Dynamic threshold rule: a set of non-overlapping time slots, each with its own interval.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public final class DynamicThresholdRule {

    private final UUID id;
    private final UUID numericParameterId;
    private final List<TimeSlot> timeSlots;
    private final Instant createdAt;
    private final Instant updatedAt;

    public DynamicThresholdRule(
            UUID id,
            UUID numericParameterId,
            List<TimeSlot> timeSlots,
            Instant createdAt,
            Instant updatedAt
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Rule ID cannot be null");
        }
        if (numericParameterId == null) {
            throw new IllegalArgumentException("Numeric parameter ID cannot be null");
        }
        validateSlots(timeSlots);
        this.id = id;
        this.numericParameterId = numericParameterId;
        this.timeSlots = List.copyOf(timeSlots);
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static DynamicThresholdRule create(UUID numericParameterId, List<TimeSlot> timeSlots) {
        Instant now = Instant.now();
        return new DynamicThresholdRule(UUID.randomUUID(), numericParameterId, timeSlots, now, now);
    }

    static void validateSlots(List<TimeSlot> slots) {
        if (slots == null || slots.isEmpty()) {
            throw new InvalidRuleConfigurationException("A dynamic rule requires at least one time slot");
        }
        for (int i = 0; i < slots.size(); i++) {
            for (int j = i + 1; j < slots.size(); j++) {
                if (slots.get(i).overlaps(slots.get(j))) {
                    throw new InvalidRuleConfigurationException("Time slots must not overlap");
                }
            }
        }
    }

    public UUID id() {
        return id;
    }

    public UUID numericParameterId() {
        return numericParameterId;
    }

    public List<TimeSlot> timeSlots() {
        return timeSlots;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
