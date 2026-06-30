package com.yowyob.geofence.infrastructure.adapter.out.cache;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.port.out.ParameterCachePort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * No-op cache used when Redis is disabled (e.g. unit tests).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
@ConditionalOnProperty(name = "geofence.cache.type", havingValue = "none", matchIfMissing = false)
public class NoOpParameterCacheAdapter implements ParameterCachePort {

    @Override
    public Optional<List<ObjectParameter>> getObjectParameters(UUID objectId) {
        return Optional.empty();
    }

    @Override
    public void putObjectParameters(UUID objectId, List<ObjectParameter> parameters) {
    }

    @Override
    public void evictObjectParameters(UUID objectId) {
    }

    @Override
    public Optional<ParameterMeasurement> getLastStoredMeasurement(UUID parameterId) {
        return Optional.empty();
    }

    @Override
    public void putLastStoredMeasurement(ParameterMeasurement measurement) {
    }

    @Override
    public void evictLastStoredMeasurement(UUID parameterId) {
    }
}
