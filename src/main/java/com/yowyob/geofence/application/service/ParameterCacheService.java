package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.port.out.ParameterCachePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cache-aside access to object parameters and last stored measurements.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class ParameterCacheService {

    private final ParameterCachePort cache;
    private final ParameterPersistencePort parameters;
    private final ParameterMeasurementPersistencePort measurements;

    public ParameterCacheService(
            ParameterCachePort cache,
            ParameterPersistencePort parameters,
            ParameterMeasurementPersistencePort measurements
    ) {
        this.cache = cache;
        this.parameters = parameters;
        this.measurements = measurements;
    }

    public List<ObjectParameter> getParametersForObject(UUID objectId) {
        return cache.getObjectParameters(objectId)
                .orElseGet(() -> {
                    List<ObjectParameter> loaded = parameters.findAllByObjectId(objectId);
                    cache.putObjectParameters(objectId, loaded);
                    return loaded;
                });
    }

    public void refreshObjectParameters(UUID objectId) {
        cache.putObjectParameters(objectId, parameters.findAllByObjectId(objectId));
    }

    public void evictObjectParameters(UUID objectId) {
        cache.evictObjectParameters(objectId);
    }

    public void updateCachedParameter(UUID objectId, ObjectParameter updated) {
        cache.getObjectParameters(objectId).ifPresent(existing -> {
            List<ObjectParameter> copy = new ArrayList<>(existing);
            for (int i = 0; i < copy.size(); i++) {
                if (copy.get(i).id().equals(updated.id())) {
                    copy.set(i, updated);
                    cache.putObjectParameters(objectId, copy);
                    return;
                }
            }
        });
    }

    public Optional<ParameterMeasurement> getLastStoredMeasurement(UUID parameterId) {
        return cache.getLastStoredMeasurement(parameterId)
                .or(() -> measurements.findLatestByParameterId(parameterId)
                        .map(latest -> {
                            cache.putLastStoredMeasurement(latest);
                            return latest;
                        }));
    }

    public void recordLastStoredMeasurement(ParameterMeasurement measurement) {
        cache.putLastStoredMeasurement(measurement);
    }
}
