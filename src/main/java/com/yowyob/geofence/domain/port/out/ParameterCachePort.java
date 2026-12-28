package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ObjectParameter;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cache for the object parameters read on the ingestion hot path.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface ParameterCachePort {

    Optional<List<ObjectParameter>> getObjectParameters(UUID objectId);

    void putObjectParameters(UUID objectId, List<ObjectParameter> parameters);

    void evictObjectParameters(UUID objectId);
}
