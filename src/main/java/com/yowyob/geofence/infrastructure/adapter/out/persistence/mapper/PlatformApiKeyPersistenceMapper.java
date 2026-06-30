package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.PlatformApiKey;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PlatformApiKeyEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for platform API key domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class PlatformApiKeyPersistenceMapper {

    public PlatformApiKey toDomain(PlatformApiKeyEntity entity) {
        return new PlatformApiKey(
                entity.getId(),
                entity.getPlatformId(),
                entity.getName(),
                entity.getApiKey(),
                entity.getPartialKey(),
                entity.isActive(),
                entity.getExpireAt(),
                entity.getCreatedAt(),
                entity.getRevokedAt()
        );
    }

    public PlatformApiKeyEntity toEntity(PlatformApiKey domain) {
        PlatformApiKeyEntity entity = new PlatformApiKeyEntity();
        entity.setId(domain.id());
        entity.setPlatformId(domain.platform_id());
        entity.setName(domain.name());
        entity.setApiKey(domain.api_key());
        entity.setPartialKey(domain.partial_key());
        entity.setActive(domain.isActive());
        entity.setExpireAt(domain.expire_at());
        entity.setCreatedAt(domain.created_at());
        entity.setRevokedAt(domain.revoked_at());
        return entity;
    }
}
