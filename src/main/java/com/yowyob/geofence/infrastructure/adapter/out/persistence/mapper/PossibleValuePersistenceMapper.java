package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PossibleValueEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link PossibleValue} and {@link PossibleValueEntity}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Component
public class PossibleValuePersistenceMapper {

    public PossibleValueEntity toEntity(PossibleValue domain) {
        if (domain == null) {
            return null;
        }
        return new PossibleValueEntity(
                domain.id(),
                domain.stringParameterId(),
                domain.value(),
                domain.normalized(),
                domain.triggersAlert(),
                domain.createdAt()
        );
    }

    public PossibleValue toDomain(PossibleValueEntity entity) {
        if (entity == null) {
            return null;
        }
        return new PossibleValue(
                entity.getId(),
                entity.getStringParameterId(),
                entity.getValue(),
                entity.isTriggersAlert(),
                entity.getCreatedAt()
        );
    }
}
