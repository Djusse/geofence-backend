package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimpleThresholdRuleTest {

    private static final BigDecimal TEN = new BigDecimal("10");
    private static final BigDecimal TWENTY = new BigDecimal("20");

    @Test
    void shouldCreateValidRangeRule() {
        SimpleThresholdRule rule = SimpleThresholdRule.create(UUID.randomUUID(), TEN, TWENTY, true, true);
        assertThat(rule.minThreshold()).isEqualByComparingTo(TEN);
        assertThat(rule.maxThreshold()).isEqualByComparingTo(TWENTY);
    }

    @Test
    void shouldRejectWhenNoAlertEnabled() {
        assertThatThrownBy(() -> SimpleThresholdRule.create(UUID.randomUUID(), TEN, TWENTY, false, false))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("alert");
    }

    @Test
    void shouldRejectMissingMinWhenAlertBelow() {
        assertThatThrownBy(() -> SimpleThresholdRule.create(UUID.randomUUID(), null, TWENTY, true, true))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("min_threshold");
    }

    @Test
    void shouldRejectMissingMaxWhenAlertAbove() {
        assertThatThrownBy(() -> SimpleThresholdRule.create(UUID.randomUUID(), TEN, null, true, true))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("max_threshold");
    }

    @Test
    void shouldRejectMinGreaterOrEqualMax() {
        assertThatThrownBy(() -> SimpleThresholdRule.create(UUID.randomUUID(), TWENTY, TEN, true, true))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("strictly less");
    }

    @Test
    void shouldAllowOnlyLowerBoundWhenOnlyAlertBelow() {
        SimpleThresholdRule rule = SimpleThresholdRule.create(UUID.randomUUID(), TEN, null, true, false);
        assertThat(rule.alertIfBelow()).isTrue();
        assertThat(rule.maxThreshold()).isNull();
    }
}
