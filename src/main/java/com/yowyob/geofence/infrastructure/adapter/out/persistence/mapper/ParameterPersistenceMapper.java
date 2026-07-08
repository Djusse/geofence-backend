package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.GeospatialParameterEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.NumericParameterEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ParameterEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.StringParameterEntity;

import org.springframework.stereotype.Component;

/**
 * Mapper for parameter domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class ParameterPersistenceMapper {

    public ObjectParameter toDomain(ParameterEntity entity) {
        if (entity == null) {
            return null;
        }
        ParameterType type = entity.getParameterType();
        return switch (type) {
            case NUMERIC -> {
                NumericParameterEntity numeric = (NumericParameterEntity) entity;
                yield new NumericParameter(
                        entity.getId(),
                        entity.getObjectId(),
                        entity.getName(),
                        entity.getLastValue(),
                        numeric.getStoragePrecision(),
                        entity.getCreatedAt(),
                        entity.getUpdatedAt()
                );
            }
            case STRING -> new StringParameter(
                    entity.getId(),
                    entity.getObjectId(),
                    entity.getName(),
                    entity.getLastValue(),
                    entity.getCreatedAt(),
                    entity.getUpdatedAt()
            );
            case GEOSPATIAL -> new GeospatialParameter(
                    entity.getId(),
                    entity.getObjectId(),
                    entity.getName(),
                    entity.getLastValue(),
                    entity.getCreatedAt(),
                    entity.getUpdatedAt()
            );
        };
    }

    public ParameterEntity toEntity(ObjectParameter domain) {
        if (domain == null) {
            return null;
        }
        return switch (domain.parameter_type()) {
            case NUMERIC -> {
                NumericParameter numeric = (NumericParameter) domain;
                yield new NumericParameterEntity(
                        domain.id(),
                        domain.object_id(),
                        domain.name(),
                        domain.last_value(),
                        numeric.storagePrecision(),
                        domain.created_at(),
                        domain.updated_at()
                );
            }
            case STRING -> new StringParameterEntity(
                    domain.id(),
                    domain.object_id(),
                    domain.name(),
                    domain.last_value(),
                    domain.created_at(),
                    domain.updated_at()
            );
            case GEOSPATIAL -> new GeospatialParameterEntity(
                    domain.id(),
                    domain.object_id(),
                    domain.name(),
                    domain.last_value(),
                    domain.created_at(),
                    domain.updated_at()
            );
        };
    }
}
