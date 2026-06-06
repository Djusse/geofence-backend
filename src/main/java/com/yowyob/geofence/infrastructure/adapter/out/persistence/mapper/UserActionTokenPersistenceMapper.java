package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.UserActionToken;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.UserActionTokenEntity;
import org.springframework.stereotype.Component;

/**
 * Maps user action token domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class UserActionTokenPersistenceMapper {

    public UserActionToken toDomain(UserActionTokenEntity entity) {
        if (entity == null) {
            return null;
        }
        return new UserActionToken(
                entity.getId(),
                entity.getUserId(),
                entity.getTokenHash(),
                entity.getTokenType(),
                entity.getExpiresAt(),
                entity.getUsedAt(),
                entity.getCreatedAt()
        );
    }

    public UserActionTokenEntity toEntity(UserActionToken domain) {
        if (domain == null) {
            return null;
        }
        UserActionTokenEntity entity = new UserActionTokenEntity();
        entity.setId(domain.id());
        entity.setUserId(domain.userId());
        entity.setTokenHash(domain.tokenHash());
        entity.setTokenType(domain.tokenType());
        entity.setExpiresAt(domain.expiresAt());
        entity.setUsedAt(domain.usedAt());
        entity.setCreatedAt(domain.createdAt());
        return entity;
    }
}
