package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PlatformObjectEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for platform object domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class PlatformObjectPersistenceMapper {

    public PlatformObject toDomain(PlatformObjectEntity entity) {
        if (entity == null) {
            return null;
        }
        return new PlatformObject(
                entity.getId(),
                entity.getPlatformId(),
                entity.getName(),
                entity.getExternalIdentifier(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDescription(),
                entity.getObjectType(),
                entity.getExternalUserId()
        );
    }

    public PlatformObjectEntity toEntity(PlatformObject domain) {
        if (domain == null) {
            return null;
        }
        return new PlatformObjectEntity(
                domain.id(),
                domain.platform_id(),
                domain.name(),
                domain.external_identifier(),
                domain.isActive(),
                domain.created_at(),
                domain.updated_at(),
                domain.description(),
                domain.objectType(),
                domain.external_user_id()
        );
    }
}
