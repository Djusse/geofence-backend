package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.support.GeoMath;
import com.yowyob.geofence.config.IngestionProperties;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.StorageOutcome;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeospatialMeasurementStorageAgentServiceTest {

    private static final GeometryFactory GF = new GeometryFactory(new PrecisionModel(), 4326);

    private ParameterMeasurementPersistencePort measurements;
    private ParameterCacheService parameterCache;
    private GeospatialMeasurementStorageAgentService agent;
    private GeospatialParameter parameter;

    @BeforeEach
    void setUp() {
        measurements = mock(ParameterMeasurementPersistencePort.class);
        parameterCache = mock(ParameterCacheService.class);
        IngestionProperties props = new IngestionProperties();
        props.setGeospatialMinDistanceMeters(10.0);
        agent = new GeospatialMeasurementStorageAgentService(measurements, parameterCache, props);
        parameter = GeospatialParameter.create(UUID.randomUUID(), "pos", "{}");
    }

    @Test
    void storesFirstPoint() {
        ParameterMeasurement candidate = measure(2.35, 48.85);
        when(measurements.save(any())).thenReturn(candidate);

        MeasurementStorageResult result = agent.storeIfSignificant(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.STORED);
        verify(measurements).save(candidate);
    }

    @Test
    void skipsWhenWithinMinDistance() {
        UUID paramId = parameter.id();
        Point base = point(2.35, 48.85);
        when(parameterCache.getLastStoredMeasurement(paramId)).thenReturn(Optional.of(
                ParameterMeasurement.geospatial(paramId, base, null, Instant.now())
        ));
        Point nearby = offsetMeters(base, 5.0);
        ParameterMeasurement candidate = ParameterMeasurement.geospatial(paramId, nearby, null, Instant.now());

        MeasurementStorageResult result = agent.storeIfSignificant(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.SKIPPED_STORAGE);
        assertThat(GeoMath.haversineMeters(base, nearby)).isLessThan(10.0);
        verify(measurements, never()).save(any());
    }

    @Test
    void storesWhenBeyondMinDistance() {
        UUID paramId = parameter.id();
        Point base = point(2.35, 48.85);
        when(parameterCache.getLastStoredMeasurement(paramId)).thenReturn(Optional.of(
                ParameterMeasurement.geospatial(paramId, base, null, Instant.now())
        ));
        Point far = offsetMeters(base, 15.0);
        ParameterMeasurement candidate = ParameterMeasurement.geospatial(paramId, far, null, Instant.now());
        when(measurements.save(any())).thenReturn(candidate);

        MeasurementStorageResult result = agent.storeIfSignificant(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.STORED);
        verify(measurements).save(candidate);
    }

    private static ParameterMeasurement measure(double lon, double lat) {
        return ParameterMeasurement.geospatial(UUID.randomUUID(), point(lon, lat), null, Instant.now());
    }

    private static Point point(double lon, double lat) {
        return GF.createPoint(new Coordinate(lon, lat));
    }

    /** Approximate offset north by {@code meters} at the given latitude. */
    private static Point offsetMeters(Point base, double meters) {
        double dLat = meters / 111_320.0;
        return point(base.getX(), base.getY() + dLat);
    }
}
