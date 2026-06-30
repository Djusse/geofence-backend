package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;

/**
 * Storage agent for NUMERIC parameters: persists a reading only when it differs
 * from the last stored value by at least the parameter's storage precision.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface NumericMeasurementStorageAgent {

    MeasurementStorageResult storeIfSignificant(NumericParameter parameter, ParameterMeasurement candidate);
}
