package com.yowyob.geofence.infrastructure.adapter.out.cache;

import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.infrastructure.adapter.out.cache.dto.CachedMeasurementDto;
import com.yowyob.geofence.infrastructure.adapter.out.cache.dto.CachedParameterDto;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class ParameterCacheMapper {

    private static final GeometryFactory GEOMETRY_FACTORY =
            new GeometryFactory(new PrecisionModel(), 4326);

    public CachedParameterDto toDto(ObjectParameter parameter) {
        BigDecimal precision = parameter instanceof NumericParameter numeric
                ? numeric.storagePrecision()
                : null;
        return new CachedParameterDto(
                parameter.id(),
                parameter.object_id(),
                parameter.name(),
                parameter.last_value(),
                parameter.parameter_type(),
                precision,
                parameter.created_at(),
                parameter.updated_at()
        );
    }

    public ObjectParameter toDomain(CachedParameterDto dto) {
        return switch (dto.parameterType()) {
            case NUMERIC -> new NumericParameter(
                    dto.id(), dto.objectId(), dto.name(), dto.lastValue(),
                    dto.storagePrecision(), dto.createdAt(), dto.updatedAt()
            );
            case STRING -> new StringParameter(
                    dto.id(), dto.objectId(), dto.name(), dto.lastValue(),
                    dto.createdAt(), dto.updatedAt()
            );
            case GEOSPATIAL -> new GeospatialParameter(
                    dto.id(), dto.objectId(), dto.name(), dto.lastValue(),
                    dto.createdAt(), dto.updatedAt()
            );
        };
    }

    public List<ObjectParameter> toDomainList(List<CachedParameterDto> dtos) {
        return dtos.stream().map(this::toDomain).toList();
    }

    public CachedMeasurementDto toDto(ParameterMeasurement measurement) {
        Double lon = null;
        Double lat = null;
        if (measurement.geoPoint() != null) {
            lon = measurement.geoPoint().getX();
            lat = measurement.geoPoint().getY();
        }
        return new CachedMeasurementDto(
                measurement.id(),
                measurement.parameterId(),
                measurement.parameterType(),
                measurement.numericValue(),
                measurement.stringValue(),
                lon,
                lat,
                measurement.rawJson(),
                measurement.recordedAt(),
                measurement.occurrenceCount()
        );
    }

    public ParameterMeasurement toDomain(CachedMeasurementDto dto) {
        Point point = null;
        if (dto.longitude() != null && dto.latitude() != null) {
            point = GEOMETRY_FACTORY.createPoint(new Coordinate(dto.longitude(), dto.latitude()));
        }
        return new ParameterMeasurement(
                dto.id(),
                dto.parameterId(),
                dto.parameterType(),
                dto.numericValue(),
                dto.stringValue(),
                point,
                dto.rawJson(),
                dto.recordedAt(),
                dto.occurrenceCount()
        );
    }
}
