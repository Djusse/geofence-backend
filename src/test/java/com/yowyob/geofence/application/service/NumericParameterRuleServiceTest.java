package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.TrendRule;
import com.yowyob.geofence.domain.model.TrendType;
import com.yowyob.geofence.domain.exception.ParameterTypeMismatchException;
import com.yowyob.geofence.domain.port.in.ManageNumericParameterRulesUseCase.TimeSlotInput;
import com.yowyob.geofence.domain.port.out.NumericRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NumericParameterRuleServiceTest {

    private PlatformObjectPersistencePort objectPort;
    private ParameterPersistencePort parameterPort;
    private NumericRulePersistencePort rulePort;
    private NumericParameterRuleService service;

    private UUID platformId;
    private UUID objectId;
    private UUID parameterId;

    @BeforeEach
    void setUp() {
        objectPort = mock(PlatformObjectPersistencePort.class);
        parameterPort = mock(ParameterPersistencePort.class);
        rulePort = mock(NumericRulePersistencePort.class);
        service = new NumericParameterRuleService(
                new ParameterRuleSupport(objectPort, parameterPort), rulePort
        );

        platformId = UUID.randomUUID();
        objectId = UUID.randomUUID();
        parameterId = UUID.randomUUID();

        PlatformObject object = new PlatformObject(
                objectId, platformId, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        when(objectPort.findById(objectId)).thenReturn(Optional.of(object));
        NumericParameter param = new NumericParameter(parameterId, objectId, "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        when(parameterPort.findById(parameterId)).thenReturn(Optional.of(param));

        when(rulePort.findSimpleByParameterId(parameterId)).thenReturn(Optional.empty());
        when(rulePort.findDynamicByParameterId(parameterId)).thenReturn(Optional.empty());
        when(rulePort.findTrendByParameterId(parameterId)).thenReturn(Optional.empty());
        when(rulePort.saveSimple(any())).thenAnswer(inv -> inv.getArgument(0));
        when(rulePort.saveDynamic(any())).thenAnswer(inv -> inv.getArgument(0));
        when(rulePort.saveTrend(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void shouldSetSimpleThreshold() {
        SimpleThresholdRule rule = service.setSimpleThreshold(
                platformId, objectId, parameterId, new BigDecimal("10"), new BigDecimal("20"), true, true
        );
        assertThat(rule.minThreshold()).isEqualByComparingTo("10");
        verify(rulePort).deleteSimpleByParameterId(parameterId);
    }

    @Test
    void shouldSetDynamicThreshold() {
        DynamicThresholdRule rule = service.setDynamicThreshold(platformId, objectId, parameterId, List.of(
                new TimeSlotInput(LocalTime.of(8, 0), LocalTime.of(12, 0), new BigDecimal("5"), new BigDecimal("15"), true, true)
        ));
        assertThat(rule.timeSlots()).hasSize(1);
    }

    @Test
    void shouldSetTrend() {
        TrendRule rule = service.setTrend(platformId, objectId, parameterId, TrendType.HAUSSE, new BigDecimal("20"), 15);
        assertThat(rule.trendType()).isEqualTo(TrendType.HAUSSE);
    }

    /**
     * P3 : the three numeric rule kinds are stored in three distinct tables and may now
     * coexist. Keeping a trend rule must not prevent adding a simple threshold.
     */
    @Test
    void shouldAllowSimpleThresholdWhenTrendAlreadyExists() {
        when(rulePort.findTrendByParameterId(parameterId))
                .thenReturn(Optional.of(TrendRule.create(parameterId, TrendType.HAUSSE, new BigDecimal("10"), 5)));

        SimpleThresholdRule rule = service.setSimpleThreshold(
                platformId, objectId, parameterId, new BigDecimal("1"), new BigDecimal("2"), true, true
        );

        assertThat(rule.minThreshold()).isEqualByComparingTo("1");
        verify(rulePort).saveSimple(any());
        verify(rulePort, never()).deleteTrendByParameterId(any());
    }

    @Test
    void shouldAllowTrendWhenSimpleAlreadyExists() {
        when(rulePort.findSimpleByParameterId(parameterId))
                .thenReturn(Optional.of(SimpleThresholdRule.create(parameterId, new BigDecimal("1"), new BigDecimal("2"), true, true)));

        TrendRule rule = service.setTrend(platformId, objectId, parameterId, TrendType.BAISSE, new BigDecimal("10"), 5);

        assertThat(rule.trendType()).isEqualTo(TrendType.BAISSE);
        verify(rulePort).saveTrend(any());
        verify(rulePort, never()).deleteSimpleByParameterId(any());
    }

    @Test
    void shouldAllowReplacingSameKind() {
        when(rulePort.findSimpleByParameterId(parameterId))
                .thenReturn(Optional.of(SimpleThresholdRule.create(parameterId, new BigDecimal("1"), new BigDecimal("2"), true, true)));

        SimpleThresholdRule rule = service.setSimpleThreshold(
                platformId, objectId, parameterId, new BigDecimal("3"), new BigDecimal("4"), true, true
        );
        assertThat(rule.minThreshold()).isEqualByComparingTo("3");
    }

    @Test
    void shouldRejectInvalidDynamicWithOverlappingSlots() {
        assertThatThrownBy(() -> service.setDynamicThreshold(platformId, objectId, parameterId, List.of(
                new TimeSlotInput(LocalTime.of(8, 0), LocalTime.of(12, 0), new BigDecimal("5"), new BigDecimal("15"), true, true),
                new TimeSlotInput(LocalTime.of(11, 0), LocalTime.of(13, 0), new BigDecimal("5"), new BigDecimal("15"), true, true)
        ))).isInstanceOf(InvalidRuleConfigurationException.class);
    }

    @Test
    void shouldClearAllRules() {
        service.clearRules(platformId, objectId, parameterId);
        verify(rulePort).deleteSimpleByParameterId(parameterId);
        verify(rulePort).deleteDynamicByParameterId(parameterId);
        verify(rulePort).deleteTrendByParameterId(parameterId);
    }

    @Test
    void shouldRejectWhenParameterIsNotNumeric() {
        StringParameter str = new StringParameter(parameterId, objectId, "s", "{}", Instant.now(), Instant.now());
        when(parameterPort.findById(parameterId)).thenReturn(Optional.of(str));

        assertThatThrownBy(() -> service.setTrend(platformId, objectId, parameterId, TrendType.HAUSSE, new BigDecimal("10"), 5))
                .isInstanceOf(ParameterTypeMismatchException.class);
    }
}
