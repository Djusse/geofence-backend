package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DynamicThresholdRuleTest {

    private TimeSlot slot(String start, String end) {
        return TimeSlot.create(
                LocalTime.parse(start), LocalTime.parse(end),
                new BigDecimal("5"), new BigDecimal("15"), true, true
        );
    }

    @Test
    void shouldCreateWithNonOverlappingSlots() {
        DynamicThresholdRule rule = DynamicThresholdRule.create(
                UUID.randomUUID(), List.of(slot("08:00", "12:00"), slot("12:00", "18:00"))
        );
        assertThat(rule.timeSlots()).hasSize(2);
    }

    @Test
    void shouldRejectEmptySlots() {
        assertThatThrownBy(() -> DynamicThresholdRule.create(UUID.randomUUID(), List.of()))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("at least one");
    }

    @Test
    void shouldRejectOverlappingSlots() {
        assertThatThrownBy(() -> DynamicThresholdRule.create(
                UUID.randomUUID(), List.of(slot("08:00", "12:00"), slot("11:00", "13:00"))
        )).isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("overlap");
    }
}
