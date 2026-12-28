package com.yowyob.geofence.infrastructure.adapter.out.cache;

import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.infrastructure.adapter.out.cache.dto.CachedParameterDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class ParameterCacheMapper {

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
}
