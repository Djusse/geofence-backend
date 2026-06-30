package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;

/**
 * Storage agent for STRING parameters: aggregates consecutive identical values
 * by incrementing occurrence_count instead of inserting duplicate rows.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface StringMeasurementStorageAgent {

    MeasurementStorageResult storeOrAggregate(ObjectParameter parameter, ParameterMeasurement candidate);
}
