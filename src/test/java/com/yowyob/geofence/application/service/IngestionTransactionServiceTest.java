package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.IngestionTransactionService.IngestOutcome;
import com.yowyob.geofence.application.service.support.MeasurementValueParser;
import com.yowyob.geofence.config.IngestionProperties;
import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IngestionTransactionServiceTest {

    private PlatformObjectPersistencePort objects;
    private ParameterPersistencePort parameters;
    private ParameterMeasurementPersistencePort measurements;
    private ParameterCacheService parameterCache;
    private RuleEvaluationService ruleEvaluation;
    private RecipientResolver recipientResolver;
    private IngestionTransactionService service;

    private UUID objectId;
    private ObjectParameter numeric;
    private ObjectParameter string;

    @BeforeEach
    void setUp() {
        objects = mock(PlatformObjectPersistencePort.class);
        parameters = mock(ParameterPersistencePort.class);
        measurements = mock(ParameterMeasurementPersistencePort.class);
        parameterCache = mock(ParameterCacheService.class);
        ruleEvaluation = mock(RuleEvaluationService.class);
        recipientResolver = mock(RecipientResolver.class);

        var numericAgent = new NumericMeasurementStorageAgentService(measurements, parameterCache);
        var stringAgent = new StringMeasurementStorageAgentService(measurements, parameterCache);
        var geospatialAgent = new GeospatialMeasurementStorageAgentService(
                measurements, parameterCache, new IngestionProperties()
        );

        service = new IngestionTransactionService(
                objects, parameters, parameterCache, ruleEvaluation, recipientResolver,
                new MeasurementValueParser(),
                numericAgent, stringAgent, geospatialAgent
        );

        objectId = UUID.randomUUID();
        UUID platformId = UUID.randomUUID();
        PlatformObject object = new PlatformObject(objectId, platformId, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now());
        when(objects.findById(objectId)).thenReturn(Optional.of(object));
        numeric = new NumericParameter(UUID.randomUUID(), objectId, "temp", "{}", BigDecimal.ONE, Instant.now(), Instant.now());
        string = new StringParameter(UUID.randomUUID(), objectId, "status", "{}", Instant.now(), Instant.now());
        when(parameterCache.getParametersForObject(objectId)).thenReturn(List.of(numeric, string));
        when(parameters.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(measurements.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(parameterCache.getLastStoredMeasurement(any())).thenReturn(Optional.empty());
        when(recipientResolver.resolve(any())).thenReturn(ResolvedRecipient.none(platformId));
        when(ruleEvaluation.evaluate(any(), any(), any(), any())).thenReturn(List.of());
    }

    @Test
    void ingestsKnownParametersAndIgnoresUnknown() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("temp", 42);
        values.put("status", "ON");
        values.put("ghost", 1);

        IngestOutcome outcome = service.ingest(objectId, values, null);

        assertThat(outcome.result().accepted()).containsExactlyInAnyOrder("temp", "status");
        assertThat(outcome.result().stored()).containsExactlyInAnyOrder("temp", "status");
        assertThat(outcome.result().ignored()).hasSize(1);
        verify(parameterCache, org.mockito.Mockito.times(2)).updateCachedParameter(eq(objectId), any());
    }

    @Test
    void skipsNumericStorageWhenDeltaBelowPrecision() {
        UUID paramId = numeric.id();
        when(parameterCache.getLastStoredMeasurement(paramId)).thenReturn(Optional.of(
                ParameterMeasurement.numeric(paramId, new BigDecimal("42"), null, Instant.now())
        ));

        IngestOutcome outcome = service.ingest(objectId, Map.of("temp", 42.5), null);

        assertThat(outcome.result().skippedStorage()).hasSize(1);
        assertThat(outcome.result().stored()).isEmpty();
    }

    @Test
    void invalidNumericValueIsIgnoredWithReason() {
        IngestOutcome outcome = service.ingest(objectId, Map.of("temp", "not-a-number"), null);
        assertThat(outcome.result().accepted()).isEmpty();
        assertThat(outcome.result().ignored()).hasSize(1);
    }

    @Test
    void throwsWhenObjectNotFound() {
        UUID missing = UUID.randomUUID();
        when(objects.findById(missing)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.ingest(missing, Map.of("temp", 1), null))
                .isInstanceOf(PlatformObjectNotFoundException.class);
    }

    @Test
    void throwsWhenObjectInactive() {
        UUID inactiveId = UUID.randomUUID();
        PlatformObject inactive = new PlatformObject(inactiveId, UUID.randomUUID(), "Obj", UUID.randomUUID(), false, Instant.now(), Instant.now());
        when(objects.findById(inactiveId)).thenReturn(Optional.of(inactive));
        assertThatThrownBy(() -> service.ingest(inactiveId, Map.of("temp", 1), null))
                .isInstanceOf(InactivePlatformObjectException.class);
    }

    @Test
    void throwsWhenPayloadEmpty() {
        assertThatThrownBy(() -> service.ingest(objectId, Map.of(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
