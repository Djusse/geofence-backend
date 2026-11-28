package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.MobileConfigToken;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.MobileConfigTokenEntity;
import org.springframework.stereotype.Component;

/**
 * Maps mobile configuration token domain models and JPA entities (L8).
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
@Component
public class MobileConfigTokenPersistenceMapper {

    public MobileConfigToken toDomain(MobileConfigTokenEntity entity) {
        if (entity == null) {
            return null;
        }
        return new MobileConfigToken(
                entity.getId(),
                entity.getObjectId(),
                entity.getDeviceId(),
                entity.getTokenHash(),
                entity.getExpiresAt(),
                entity.getRevokedAt(),
                entity.getLastUsedAt(),
                entity.getUseCount(),
                entity.getCreatedBy(),
                entity.getCreatedAt()
        );
    }

    public MobileConfigTokenEntity toEntity(MobileConfigToken domain) {
        if (domain == null) {
            return null;
        }
        MobileConfigTokenEntity entity = new MobileConfigTokenEntity();
        entity.setId(domain.id());
        entity.setObjectId(domain.object_id());
        entity.setDeviceId(domain.device_id());
        entity.setTokenHash(domain.token_hash());
        entity.setExpiresAt(domain.expires_at());
        entity.setRevokedAt(domain.revoked_at());
        entity.setLastUsedAt(domain.last_used_at());
        entity.setUseCount(domain.use_count());
        entity.setCreatedBy(domain.created_by());
        entity.setCreatedAt(domain.created_at());
        return entity;
    }
}
