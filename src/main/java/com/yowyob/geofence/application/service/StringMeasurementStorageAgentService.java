package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.port.in.StringMeasurementStorageAgent;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * Aggregates consecutive identical STRING readings by incrementing occurrence_count
 * on the latest stored row instead of inserting a duplicate.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class StringMeasurementStorageAgentService implements StringMeasurementStorageAgent {

    private final ParameterMeasurementPersistencePort measurements;
    private final ParameterCacheService parameterCache;

    public StringMeasurementStorageAgentService(
            ParameterMeasurementPersistencePort measurements,
            ParameterCacheService parameterCache
    ) {
        this.measurements = measurements;
        this.parameterCache = parameterCache;
    }

    @Override
    public MeasurementStorageResult storeOrAggregate(ObjectParameter parameter, ParameterMeasurement candidate) {
        return parameterCache.getLastStoredMeasurement(parameter.id())
                .filter(latest -> Objects.equals(latest.stringValue(), candidate.stringValue()))
                .map(latest -> {
                    ParameterMeasurement updated = measurements.incrementOccurrence(
                            latest.id(), candidate.recordedAt()
                    );
                    parameterCache.recordLastStoredMeasurement(updated);
                    return MeasurementStorageResult.aggregated(updated);
                })
                .orElseGet(() -> {
                    ParameterMeasurement saved = measurements.save(candidate);
                    parameterCache.recordLastStoredMeasurement(saved);
                    return MeasurementStorageResult.stored(saved);
                });
    }
}
