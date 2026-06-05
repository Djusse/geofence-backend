package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.DuplicatePossibleValueException;
import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import com.yowyob.geofence.domain.exception.ParameterTypeMismatchException;
import com.yowyob.geofence.domain.exception.RuleNotFoundException;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.in.ManageStringParameterRulesUseCase.PossibleValueInput;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StringParameterRuleServiceTest {

    private PlatformObjectPersistencePort objectPort;
    private ParameterPersistencePort parameterPort;
    private PossibleValuePersistencePort valuePort;
    private StringParameterRuleService service;

    private UUID platformId;
    private UUID objectId;
    private UUID parameterId;

    @BeforeEach
    void setUp() {
        objectPort = mock(PlatformObjectPersistencePort.class);
        parameterPort = mock(ParameterPersistencePort.class);
        valuePort = mock(PossibleValuePersistencePort.class);
        service = new StringParameterRuleService(
                new ParameterRuleSupport(objectPort, parameterPort), valuePort
        );

        platformId = UUID.randomUUID();
        objectId = UUID.randomUUID();
        parameterId = UUID.randomUUID();

        PlatformObject object = new PlatformObject(
                objectId, platformId, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        when(objectPort.findById(objectId)).thenReturn(Optional.of(object));
        StringParameter param = new StringParameter(parameterId, objectId, "status", "{}", Instant.now(), Instant.now());
        when(parameterPort.findById(parameterId)).thenReturn(Optional.of(param));
    }

    @Test
    void shouldAddPossibleValue() {
        when(valuePort.findByParameterAndNormalized(eq(parameterId), any())).thenReturn(Optional.empty());
        when(valuePort.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PossibleValue saved = service.addPossibleValue(platformId, objectId, parameterId, "Marche", true);

        assertThat(saved.value()).isEqualTo("Marche");
        verify(valuePort).save(any(PossibleValue.class));
    }

    @Test
    void shouldRejectDuplicateValueCaseInsensitive() {
        PossibleValue existing = PossibleValue.create(parameterId, "marche", false);
        when(valuePort.findByParameterAndNormalized(parameterId, "marche")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.addPossibleValue(platformId, objectId, parameterId, "MARCHE", false))
                .isInstanceOf(DuplicatePossibleValueException.class);
    }

    @Test
    void shouldRejectWhenParameterIsNotString() {
        NumericParameter numeric = new NumericParameter(parameterId, objectId, "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        when(parameterPort.findById(parameterId)).thenReturn(Optional.of(numeric));

        assertThatThrownBy(() -> service.addPossibleValue(platformId, objectId, parameterId, "x", false))
                .isInstanceOf(ParameterTypeMismatchException.class);
    }

    @Test
    void shouldReplaceValuesAndRejectDuplicatesInPayload() {
        assertThatThrownBy(() -> service.replacePossibleValues(platformId, objectId, parameterId, List.of(
                new PossibleValueInput("Marche", false),
                new PossibleValueInput("marche", true)
        ))).isInstanceOf(DuplicatePossibleValueException.class);
    }

    @Test
    void shouldRejectEmptyReplacement() {
        assertThatThrownBy(() -> service.replacePossibleValues(platformId, objectId, parameterId, List.of()))
                .isInstanceOf(InvalidRuleConfigurationException.class);
    }

    @Test
    void shouldReplaceValuesClearingPrevious() {
        when(valuePort.save(any())).thenAnswer(inv -> inv.getArgument(0));

        List<PossibleValue> result = service.replacePossibleValues(platformId, objectId, parameterId, List.of(
                new PossibleValueInput("Marche", false),
                new PossibleValueInput("Arret", true)
        ));

        assertThat(result).hasSize(2);
        verify(valuePort).deleteAllByStringParameterId(parameterId);
    }

    @Test
    void shouldDeletePossibleValue() {
        UUID valueId = UUID.randomUUID();
        PossibleValue existing = new PossibleValue(valueId, parameterId, "Marche", false, Instant.now());
        when(valuePort.findById(valueId)).thenReturn(Optional.of(existing));

        service.deletePossibleValue(platformId, objectId, parameterId, valueId);

        verify(valuePort).deleteById(valueId);
    }

    @Test
    void shouldRejectDeleteOfValueFromAnotherParameter() {
        UUID valueId = UUID.randomUUID();
        PossibleValue existing = new PossibleValue(valueId, UUID.randomUUID(), "Marche", false, Instant.now());
        when(valuePort.findById(valueId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.deletePossibleValue(platformId, objectId, parameterId, valueId))
                .isInstanceOf(RuleNotFoundException.class);
    }
}
