package com.yowyob.geofence.application.service.evaluator;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.model.RuleEvaluation;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StringRuleEvaluatorTest {

    private PossibleValuePersistencePort possibleValues;
    private StringRuleEvaluator evaluator;
    private ObjectParameter param;
    private UUID parameterId;

    @BeforeEach
    void setUp() {
        possibleValues = mock(PossibleValuePersistencePort.class);
        evaluator = new StringRuleEvaluator(possibleValues);
        parameterId = UUID.randomUUID();
        param = new StringParameter(parameterId, UUID.randomUUID(), "status", "{}", Instant.now(), Instant.now());
    }

    private ParameterMeasurement measure(String value) {
        return ParameterMeasurement.string(parameterId, value, null, Instant.now());
    }

    @Test
    void raisesAlertForValueThatTriggers() {
        when(possibleValues.findAllByStringParameterId(parameterId)).thenReturn(List.of(
                PossibleValue.create(parameterId, "Marche", false),
                PossibleValue.create(parameterId, "Panne", true)
        ));
        List<RuleEvaluation> result = evaluator.evaluate(param, measure("Panne"));
        assertThat(result).hasSize(1);
        assertThat(result.get(0).isViolated()).isTrue();
        assertThat(result.get(0).ruleType()).isEqualTo(RuleType.POSSIBLE_VALUE);
    }

    @Test
    void noAlertForNonTriggeringValue() {
        when(possibleValues.findAllByStringParameterId(parameterId)).thenReturn(List.of(
                PossibleValue.create(parameterId, "Marche", false)
        ));
        List<RuleEvaluation> result = evaluator.evaluate(param, measure("marche"));
        assertThat(result).hasSize(1);
        assertThat(result.get(0).isViolated()).isFalse();
    }

    @Test
    void unknownValueDoesNotRaiseAlert() {
        when(possibleValues.findAllByStringParameterId(parameterId)).thenReturn(List.of(
                PossibleValue.create(parameterId, "Marche", true)
        ));
        List<RuleEvaluation> result = evaluator.evaluate(param, measure("Inconnu"));
        assertThat(result).hasSize(1);
        assertThat(result.get(0).isViolated()).isFalse();
    }

    @Test
    void noRulesConfiguredYieldsNoEvaluation() {
        when(possibleValues.findAllByStringParameterId(parameterId)).thenReturn(List.of());
        assertThat(evaluator.evaluate(param, measure("anything"))).isEmpty();
    }
}
