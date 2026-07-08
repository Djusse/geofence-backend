package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.StorageOutcome;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StringMeasurementStorageAgentServiceTest {

    private ParameterMeasurementPersistencePort measurements;
    private ParameterCacheService parameterCache;
    private StringMeasurementStorageAgentService agent;
    private StringParameter parameter;

    @BeforeEach
    void setUp() {
        measurements = mock(ParameterMeasurementPersistencePort.class);
        parameterCache = mock(ParameterCacheService.class);
        agent = new StringMeasurementStorageAgentService(measurements, parameterCache);
        parameter = StringParameter.create(UUID.randomUUID(), "status", "{}");
    }

    @Test
    void storesFirstReading() {
        ParameterMeasurement candidate = ParameterMeasurement.string(
                parameter.id(), "ON", null, Instant.now()
        );
        when(measurements.save(any())).thenReturn(candidate);

        MeasurementStorageResult result = agent.storeOrAggregate(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.STORED);
        verify(measurements).save(candidate);
    }

    @Test
    void aggregatesIdenticalValue() {
        UUID paramId = parameter.id();
        Instant now = Instant.now();
        ParameterMeasurement latest = new ParameterMeasurement(
                UUID.randomUUID(), paramId, parameter.parameter_type(),
                null, "ON", null, null, now.minusSeconds(60), 1
        );
        when(parameterCache.getLastStoredMeasurement(paramId)).thenReturn(Optional.of(latest));
        ParameterMeasurement aggregated = latest.withOccurrenceCount(2);
        when(measurements.incrementOccurrence(eq(latest.id()), any())).thenReturn(aggregated);

        ParameterMeasurement candidate = ParameterMeasurement.string(paramId, "ON", null, now);
        MeasurementStorageResult result = agent.storeOrAggregate(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.AGGREGATED);
        assertThat(result.effectiveMeasurement().occurrenceCount()).isEqualTo(2);
        verify(measurements).incrementOccurrence(latest.id(), now);
    }
}
