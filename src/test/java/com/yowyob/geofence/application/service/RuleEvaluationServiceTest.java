package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.evaluator.RuleEvaluator;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertEvaluationState;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.model.RuleEvaluation;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.port.out.AlertStatePersistencePort;
import com.yowyob.geofence.domain.port.out.AlertStatePersistencePort.RuleKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RuleEvaluationServiceTest {

    private static final RuleKey THRESHOLD = new RuleKey(RuleType.SIMPLE_THRESHOLD, RuleEvaluation.SINGLE_RULE);

    private AlertStatePersistencePort states;
    private AlertService alertService;
    private RuleEvaluator evaluator;
    private RuleEvaluationService service;

    private PlatformObject object;
    private ObjectParameter param;
    private ParameterMeasurement measurement;
    private ResolvedRecipient recipient;
    private final RuleViolation violation =
            new RuleViolation(RuleType.SIMPLE_THRESHOLD, Severity.WARNING, "25", "above max");

    @BeforeEach
    void setUp() {
        states = mock(AlertStatePersistencePort.class);
        alertService = mock(AlertService.class);
        evaluator = mock(RuleEvaluator.class);
        when(evaluator.supports()).thenReturn(ParameterType.NUMERIC);
        service = new RuleEvaluationService(List.of(evaluator), states, alertService, true);

        UUID objectId = UUID.randomUUID();
        UUID parameterId = UUID.randomUUID();
        object = new PlatformObject(objectId, UUID.randomUUID(), "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now());
        param = new NumericParameter(parameterId, objectId, "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        measurement = ParameterMeasurement.numeric(parameterId, new BigDecimal("25"), null, Instant.now());
        recipient = ResolvedRecipient.none(UUID.randomUUID());

        when(alertService.raise(any(), any(), any(), any())).thenReturn(
                Alert.raise(objectId, UUID.randomUUID(), param, null, null, null, violation)
        );
    }

    @Test
    void raisesAlertOnFirstViolation() {
        when(evaluator.evaluate(param, measurement)).thenReturn(List.of(RuleEvaluation.violated(violation)));
        when(states.findAll(param.id())).thenReturn(Map.of(THRESHOLD, AlertEvaluationState.OK));

        List<Alert> raised = service.evaluate(object, param, measurement, recipient);

        assertThat(raised).hasSize(1);
        verify(alertService, times(1)).raise(any(), any(), any(), any());
        verify(states).save(param.id(), THRESHOLD, AlertEvaluationState.VIOLATED);
    }

    @Test
    void suppressesRepeatedViolationWhileAlreadyViolated() {
        when(evaluator.evaluate(param, measurement)).thenReturn(List.of(RuleEvaluation.violated(violation)));
        when(states.findAll(param.id())).thenReturn(Map.of(THRESHOLD, AlertEvaluationState.VIOLATED));

        List<Alert> raised = service.evaluate(object, param, measurement, recipient);

        assertThat(raised).isEmpty();
        verify(alertService, never()).raise(any(), any(), any(), any());
    }

    @Test
    void resetsStateWhenBackToNormal() {
        when(evaluator.evaluate(param, measurement)).thenReturn(List.of(RuleEvaluation.ok(RuleType.SIMPLE_THRESHOLD)));
        when(states.findAll(param.id())).thenReturn(Map.of(THRESHOLD, AlertEvaluationState.VIOLATED));

        service.evaluate(object, param, measurement, recipient);

        verify(states).save(param.id(), THRESHOLD, AlertEvaluationState.OK);
        verify(alertService, never()).raise(any(), any(), any(), any());
    }

    @Test
    void noEvaluatorForTypeYieldsNoAlerts() {
        when(evaluator.supports()).thenReturn(ParameterType.STRING);
        RuleEvaluationService other = new RuleEvaluationService(List.of(evaluator), states, alertService, true);
        assertThat(other.evaluate(object, param, measurement, recipient)).isEmpty();
    }

    @Test
    void debounceDisabledRaisesEveryViolation() {
        RuleEvaluationService noDebounce = new RuleEvaluationService(List.of(evaluator), states, alertService, false);
        when(evaluator.evaluate(param, measurement)).thenReturn(List.of(RuleEvaluation.violated(violation)));
        when(states.findAll(param.id())).thenReturn(Map.of(THRESHOLD, AlertEvaluationState.VIOLATED));

        assertThat(noDebounce.evaluate(object, param, measurement, recipient)).hasSize(1);
    }
}
