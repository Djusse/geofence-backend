package com.yowyob.geofence.application.service.evaluator;

import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.RuleEvaluation;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TimeSlot;
import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.TrendRule;
import com.yowyob.geofence.domain.model.TrendType;
import com.yowyob.geofence.domain.port.out.NumericRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NumericRuleEvaluatorTest {

    private NumericRulePersistencePort numericRules;
    private ParameterMeasurementPersistencePort measurements;
    private NumericRuleEvaluator evaluator;
    private ObjectParameter param;
    private UUID parameterId;

    @BeforeEach
    void setUp() {
        numericRules = mock(NumericRulePersistencePort.class);
        measurements = mock(ParameterMeasurementPersistencePort.class);
        evaluator = new NumericRuleEvaluator(numericRules, measurements);
        parameterId = UUID.randomUUID();
        param = new NumericParameter(parameterId, UUID.randomUUID(), "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        when(numericRules.findSimpleByParameterId(parameterId)).thenReturn(Optional.empty());
        when(numericRules.findDynamicByParameterId(parameterId)).thenReturn(Optional.empty());
        when(numericRules.findTrendByParameterId(parameterId)).thenReturn(Optional.empty());
    }

    private ParameterMeasurement measure(String value) {
        return ParameterMeasurement.numeric(parameterId, new BigDecimal(value), null, Instant.now());
    }

    @Test
    void simpleThresholdAboveMaxRaisesAlert() {
        when(numericRules.findSimpleByParameterId(parameterId)).thenReturn(Optional.of(
                SimpleThresholdRule.create(parameterId, new BigDecimal("10"), new BigDecimal("20"), true, true)
        ));
        List<RuleEvaluation> result = evaluator.evaluate(param, measure("25"));
        assertThat(result).hasSize(1);
        assertThat(result.get(0).ruleType()).isEqualTo(RuleType.SIMPLE_THRESHOLD);
        assertThat(result.get(0).isViolated()).isTrue();
    }

    @Test
    void simpleThresholdBelowMinRaisesAlert() {
        when(numericRules.findSimpleByParameterId(parameterId)).thenReturn(Optional.of(
                SimpleThresholdRule.create(parameterId, new BigDecimal("10"), new BigDecimal("20"), true, true)
        ));
        assertThat(evaluator.evaluate(param, measure("5")).get(0).isViolated()).isTrue();
    }

    @Test
    void simpleThresholdWithinRangeIsOk() {
        when(numericRules.findSimpleByParameterId(parameterId)).thenReturn(Optional.of(
                SimpleThresholdRule.create(parameterId, new BigDecimal("10"), new BigDecimal("20"), true, true)
        ));
        assertThat(evaluator.evaluate(param, measure("15")).get(0).isViolated()).isFalse();
    }

    @Test
    void dynamicThresholdUsesActiveSlot() {
        LocalTime now = LocalTime.now();
        TimeSlot slot = TimeSlot.create(
                now.minusHours(1), now.plusHours(1), new BigDecimal("10"), new BigDecimal("20"), true, true
        );
        when(numericRules.findDynamicByParameterId(parameterId)).thenReturn(Optional.of(
                DynamicThresholdRule.create(parameterId, List.of(slot))
        ));
        assertThat(evaluator.evaluate(param, measure("30")).get(0).isViolated()).isTrue();
    }

    @Test
    void trendRiseRaisesAlert() {
        when(numericRules.findTrendByParameterId(parameterId)).thenReturn(Optional.of(
                TrendRule.create(parameterId, TrendType.HAUSSE, new BigDecimal("20"), 15)
        ));
        Instant now = Instant.now();
        when(measurements.findFirstBetween(eq(parameterId), any(), any(), anyInt())).thenReturn(List.of(
                ParameterMeasurement.numeric(parameterId, new BigDecimal("100"), null, now.minus(Duration.ofMinutes(10)))
        ));
        List<RuleEvaluation> result = evaluator.evaluate(param, measure("130"));
        assertThat(result).hasSize(1);
        assertThat(result.get(0).ruleType()).isEqualTo(RuleType.TREND);
        assertThat(result.get(0).isViolated()).isTrue();
    }

    @Test
    void trendWithStableValuesIsOk() {
        when(numericRules.findTrendByParameterId(parameterId)).thenReturn(Optional.of(
                TrendRule.create(parameterId, TrendType.HAUSSE, new BigDecimal("20"), 15)
        ));
        Instant now = Instant.now();
        when(measurements.findFirstBetween(eq(parameterId), any(), any(), anyInt())).thenReturn(List.of(
                ParameterMeasurement.numeric(parameterId, new BigDecimal("100"), null, now.minus(Duration.ofMinutes(10)))
        ));
        assertThat(evaluator.evaluate(param, measure("105")).get(0).isViolated()).isFalse();
    }

    @Test
    void trendIsOkWhenTheReadingIsAloneInItsWindow() {
        when(numericRules.findTrendByParameterId(parameterId)).thenReturn(Optional.of(
                TrendRule.create(parameterId, TrendType.VARIATION, new BigDecimal("20"), 15)
        ));
        ParameterMeasurement alone = measure("130");
        when(measurements.findFirstBetween(eq(parameterId), any(), any(), anyInt())).thenReturn(List.of(alone));
        assertThat(evaluator.evaluate(param, alone).get(0).isViolated()).isFalse();
    }
}
