package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ParameterMeasurementEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link ParameterMeasurement} and its JPA entity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class ParameterMeasurementPersistenceMapper {

    public ParameterMeasurementEntity toEntity(ParameterMeasurement d) {
        return new ParameterMeasurementEntity(
                d.id(), d.parameterId(), d.parameterType(), d.numericValue(),
                d.stringValue(), d.geoPoint(), d.rawJson(), d.recordedAt(), d.occurrenceCount()
        );
    }

    public ParameterMeasurement toDomain(ParameterMeasurementEntity e) {
        return new ParameterMeasurement(
                e.getId(), e.getParameterId(), e.getParameterType(), e.getNumericValue(),
                e.getStringValue(), e.getGeoPoint(), e.getRawJson(), e.getRecordedAt(), e.getOccurrenceCount()
        );
    }
}
