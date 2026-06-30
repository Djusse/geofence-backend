package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cache for the latest parameter state used on the ingestion hot path (object
 * parameters and last stored measurements).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface ParameterCachePort {

    Optional<List<ObjectParameter>> getObjectParameters(UUID objectId);

    void putObjectParameters(UUID objectId, List<ObjectParameter> parameters);

    void evictObjectParameters(UUID objectId);

    Optional<ParameterMeasurement> getLastStoredMeasurement(UUID parameterId);

    void putLastStoredMeasurement(ParameterMeasurement measurement);

    void evictLastStoredMeasurement(UUID parameterId);
}
