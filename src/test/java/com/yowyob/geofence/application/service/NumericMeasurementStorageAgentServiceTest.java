package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.StorageOutcome;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NumericMeasurementStorageAgentServiceTest {

    private ParameterMeasurementPersistencePort measurements;
    private ParameterCacheService parameterCache;
    private NumericMeasurementStorageAgentService agent;
    private NumericParameter parameter;

    @BeforeEach
    void setUp() {
        measurements = mock(ParameterMeasurementPersistencePort.class);
        parameterCache = mock(ParameterCacheService.class);
        agent = new NumericMeasurementStorageAgentService(measurements, parameterCache);
        parameter = NumericParameter.create(UUID.randomUUID(), "temp", "{}", new BigDecimal("0.5"));
    }

    @Test
    void storesFirstReading() {
        ParameterMeasurement candidate = ParameterMeasurement.numeric(
                parameter.id(), new BigDecimal("10"), null, Instant.now()
        );
        when(measurements.save(any())).thenReturn(candidate);

        MeasurementStorageResult result = agent.storeIfSignificant(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.STORED);
        verify(measurements).save(candidate);
    }

    @Test
    void skipsWhenDeltaBelowPrecision() {
        UUID paramId = parameter.id();
        when(parameterCache.getLastStoredMeasurement(paramId)).thenReturn(Optional.of(
                ParameterMeasurement.numeric(paramId, new BigDecimal("10"), null, Instant.now())
        ));
        ParameterMeasurement candidate = ParameterMeasurement.numeric(
                paramId, new BigDecimal("10.2"), null, Instant.now()
        );

        MeasurementStorageResult result = agent.storeIfSignificant(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.SKIPPED_STORAGE);
        verify(measurements, never()).save(any());
    }

    @Test
    void storesWhenDeltaMeetsPrecision() {
        UUID paramId = parameter.id();
        when(parameterCache.getLastStoredMeasurement(paramId)).thenReturn(Optional.of(
                ParameterMeasurement.numeric(paramId, new BigDecimal("10"), null, Instant.now())
        ));
        ParameterMeasurement candidate = ParameterMeasurement.numeric(
                paramId, new BigDecimal("11"), null, Instant.now()
        );
        when(measurements.save(any())).thenReturn(candidate);

        MeasurementStorageResult result = agent.storeIfSignificant(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.STORED);
        verify(measurements).save(candidate);
    }
}
