package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.ObjectTemplate;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ObjectTemplateEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for object template domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class ObjectTemplatePersistenceMapper {

    public ObjectTemplate toDomain(ObjectTemplateEntity entity) {
        return new ObjectTemplate(
                entity.getId(),
                entity.getPlatformId(),
                entity.getName(),
                entity.getDescription(),
                entity.getParameterTypes(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public ObjectTemplateEntity toEntity(ObjectTemplate domain) {
        ObjectTemplateEntity entity = new ObjectTemplateEntity();
        entity.setId(domain.id());
        entity.setPlatformId(domain.platform_id());
        entity.setName(domain.name());
        entity.setDescription(domain.description());
        entity.setParameterTypes(domain.parameter_types_json());
        entity.setCreatedAt(domain.created_at());
        entity.setUpdatedAt(domain.updated_at());
        return entity;
    }
}
