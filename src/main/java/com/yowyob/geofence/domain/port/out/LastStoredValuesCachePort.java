package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory cache of the latest stored measurement per parameter and of parameters
 * per object, to avoid repeated database reads during high-frequency ingestion.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface LastStoredValuesCachePort {

    Optional<ParameterMeasurement> getLatestMeasurement(UUID parameterId);

    void putLatestMeasurement(ParameterMeasurement measurement);

    void removeLatestMeasurement(UUID parameterId);

    Optional<List<ObjectParameter>> getParametersByObjectId(UUID objectId);

    void putParametersByObjectId(UUID objectId, List<ObjectParameter> parameters);

    void putParameter(ObjectParameter parameter);

    void invalidateObject(UUID objectId);
}
