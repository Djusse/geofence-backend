package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeSlotTest {

    private static final BigDecimal MIN = new BigDecimal("5");
    private static final BigDecimal MAX = new BigDecimal("15");

    private TimeSlot slot(String start, String end) {
        return TimeSlot.create(LocalTime.parse(start), LocalTime.parse(end), MIN, MAX, true, true);
    }

    @Test
    void shouldDetectOverlapWithinSameDay() {
        assertThat(slot("08:00", "12:00").overlaps(slot("11:00", "14:00"))).isTrue();
    }

    @Test
    void shouldNotDetectOverlapForAdjacentSlots() {
        assertThat(slot("08:00", "12:00").overlaps(slot("12:00", "16:00"))).isFalse();
    }

    @Test
    void shouldDetectOverlapForMidnightSpanningSlot() {
        TimeSlot night = slot("22:00", "06:00");
        assertThat(night.wrapsMidnight()).isTrue();
        assertThat(night.overlaps(slot("05:00", "07:00"))).isTrue();
        assertThat(night.overlaps(slot("23:00", "23:30"))).isTrue();
    }

    @Test
    void shouldNotOverlapWhenMidnightSlotIsDisjoint() {
        TimeSlot night = slot("22:00", "06:00");
        assertThat(night.overlaps(slot("07:00", "21:00"))).isFalse();
    }

    @Test
    void shouldRejectEqualStartAndEnd() {
        assertThatThrownBy(() -> slot("08:00", "08:00"))
                .isInstanceOf(InvalidRuleConfigurationException.class);
    }
}
