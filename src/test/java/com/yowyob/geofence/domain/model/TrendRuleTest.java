package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TrendRuleTest {

    @Test
    void shouldCreateValidTrendRule() {
        TrendRule rule = TrendRule.create(UUID.randomUUID(), TrendType.HAUSSE, new BigDecimal("25"), 30);
        assertThat(rule.trendType()).isEqualTo(TrendType.HAUSSE);
        assertThat(rule.durationMinutes()).isEqualTo(30);
    }

    @Test
    void shouldRejectPercentageBelowMinimum() {
        assertThatThrownBy(() -> TrendRule.create(UUID.randomUUID(), TrendType.BAISSE, new BigDecimal("0.05"), 10))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("percentage");
    }

    @Test
    void shouldRejectPercentageAboveMaximum() {
        assertThatThrownBy(() -> TrendRule.create(UUID.randomUUID(), TrendType.VARIATION, new BigDecimal("150"), 10))
                .isInstanceOf(InvalidRuleConfigurationException.class);
    }

    @Test
    void shouldRejectNonPositiveDuration() {
        assertThatThrownBy(() -> TrendRule.create(UUID.randomUUID(), TrendType.HAUSSE, new BigDecimal("10"), 0))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("duration_minutes");
    }

    @Test
    void shouldRejectNullTrendType() {
        assertThatThrownBy(() -> TrendRule.create(UUID.randomUUID(), null, new BigDecimal("10"), 10))
                .isInstanceOf(InvalidRuleConfigurationException.class);
    }
}
