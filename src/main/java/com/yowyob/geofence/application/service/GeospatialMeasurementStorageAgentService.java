package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.support.GeoMath;
import com.yowyob.geofence.config.IngestionProperties;
import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.port.in.GeospatialMeasurementStorageAgent;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import org.springframework.stereotype.Service;

/**
 * Persists a geospatial reading only when it is at least
 * {@link IngestionProperties#getGeospatialMinDistanceMeters()} from the last stored point.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class GeospatialMeasurementStorageAgentService implements GeospatialMeasurementStorageAgent {

    private final ParameterMeasurementPersistencePort measurements;
    private final ParameterCacheService parameterCache;
    private final IngestionProperties ingestionProperties;

    public GeospatialMeasurementStorageAgentService(
            ParameterMeasurementPersistencePort measurements,
            ParameterCacheService parameterCache,
            IngestionProperties ingestionProperties
    ) {
        this.measurements = measurements;
        this.parameterCache = parameterCache;
        this.ingestionProperties = ingestionProperties;
    }

    @Override
    public MeasurementStorageResult storeIfSignificant(ObjectParameter parameter, ParameterMeasurement candidate) {
        return parameterCache.getLastStoredMeasurement(parameter.id())
                .filter(latest -> latest.geoPoint() != null && candidate.geoPoint() != null)
                .map(latest -> {
                    double meters = GeoMath.haversineMeters(latest.geoPoint(), candidate.geoPoint());
                    if (meters < ingestionProperties.getGeospatialMinDistanceMeters()) {
                        return MeasurementStorageResult.skipped(
                                candidate,
                                "within " + ingestionProperties.getGeospatialMinDistanceMeters() + " m of last stored position"
                        );
                    }
                    return stored(measurements.save(candidate));
                })
                .orElseGet(() -> stored(measurements.save(candidate)));
    }

    private MeasurementStorageResult stored(ParameterMeasurement saved) {
        parameterCache.recordLastStoredMeasurement(saved);
        return MeasurementStorageResult.stored(saved);
    }
}
