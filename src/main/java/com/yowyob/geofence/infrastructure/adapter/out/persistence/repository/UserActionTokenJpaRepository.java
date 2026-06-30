package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.UserActionTokenType;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.UserActionTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data repository for {@link UserActionTokenEntity}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface UserActionTokenJpaRepository extends JpaRepository<UserActionTokenEntity, UUID> {

    Optional<UserActionTokenEntity> findByTokenHashAndTokenType(String tokenHash, UserActionTokenType tokenType);

    void deleteByUserIdAndTokenType(UUID userId, UserActionTokenType tokenType);
}
