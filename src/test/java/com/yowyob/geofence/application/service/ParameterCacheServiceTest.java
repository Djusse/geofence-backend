package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.port.out.ParameterCachePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies cache-aside behaviour: PostgreSQL is read on miss, not on hit.
 */
class ParameterCacheServiceTest {

    private ParameterCachePort cache;
    private ParameterPersistencePort parameters;
    private ParameterMeasurementPersistencePort measurements;
    private ParameterCacheService service;

    private UUID objectId;
    private UUID parameterId;
    private NumericParameter numeric;

    @BeforeEach
    void setUp() {
        cache = mock(ParameterCachePort.class);
        parameters = mock(ParameterPersistencePort.class);
        measurements = mock(ParameterMeasurementPersistencePort.class);
        service = new ParameterCacheService(cache, parameters, measurements);

        objectId = UUID.randomUUID();
        parameterId = UUID.randomUUID();
        numeric = new NumericParameter(
                parameterId, objectId, "temp", "{}", BigDecimal.ONE, Instant.now(), Instant.now()
        );
    }

    @Test
    void loadsObjectParametersFromDatabaseOnlyOnCacheMiss() {
        when(cache.getObjectParameters(objectId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(List.of(numeric)));
        when(parameters.findAllByObjectId(objectId)).thenReturn(List.of(numeric));

        List<ObjectParameter> first = service.getParametersForObject(objectId);
        List<ObjectParameter> second = service.getParametersForObject(objectId);

        assertThat(first).hasSize(1);
        assertThat(second).hasSize(1);
        verify(parameters, times(1)).findAllByObjectId(objectId);
        verify(cache).putObjectParameters(objectId, first);
    }

    @Test
    void servesObjectParametersFromCacheWithoutDatabaseRead() {
        when(cache.getObjectParameters(objectId)).thenReturn(Optional.of(List.of(numeric)));

        service.getParametersForObject(objectId);

        verify(parameters, never()).findAllByObjectId(objectId);
    }

    @Test
    void loadsLastMeasurementFromDatabaseOnlyOnCacheMiss() {
        ParameterMeasurement fromDb = ParameterMeasurement.numeric(
                parameterId, new BigDecimal("42"), null, Instant.now()
        );
        when(cache.getLastStoredMeasurement(parameterId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(fromDb));
        when(measurements.findLatestByParameterId(parameterId)).thenReturn(Optional.of(fromDb));

        Optional<ParameterMeasurement> first = service.getLastStoredMeasurement(parameterId);
        Optional<ParameterMeasurement> second = service.getLastStoredMeasurement(parameterId);

        assertThat(first).contains(fromDb);
        assertThat(second).contains(fromDb);
        verify(measurements, times(1)).findLatestByParameterId(parameterId);
        verify(cache).putLastStoredMeasurement(fromDb);
    }

    @Test
    void servesLastMeasurementFromCacheWithoutDatabaseRead() {
        ParameterMeasurement cached = ParameterMeasurement.numeric(
                parameterId, new BigDecimal("10"), null, Instant.now()
        );
        when(cache.getLastStoredMeasurement(parameterId)).thenReturn(Optional.of(cached));

        Optional<ParameterMeasurement> result = service.getLastStoredMeasurement(parameterId);

        assertThat(result).contains(cached);
        verify(measurements, never()).findLatestByParameterId(parameterId);
    }

    @Test
    void recordLastStoredMeasurementWritesOnlyToCache() {
        ParameterMeasurement measurement = ParameterMeasurement.numeric(
                parameterId, new BigDecimal("99"), null, Instant.now()
        );

        service.recordLastStoredMeasurement(measurement);

        verify(cache).putLastStoredMeasurement(measurement);
        verify(measurements, never()).save(measurement);
    }
}
