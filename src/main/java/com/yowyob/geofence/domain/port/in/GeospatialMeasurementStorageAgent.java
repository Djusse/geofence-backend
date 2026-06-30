package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;

/**
 * Storage agent for GEOSPATIAL parameters: persists a point only when it is far
 * enough from the last stored position.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface GeospatialMeasurementStorageAgent {

    MeasurementStorageResult storeIfSignificant(ObjectParameter parameter, ParameterMeasurement candidate);
}
