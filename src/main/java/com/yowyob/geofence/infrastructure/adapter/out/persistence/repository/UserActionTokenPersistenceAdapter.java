package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.UserActionToken;
import com.yowyob.geofence.domain.model.UserActionTokenType;
import com.yowyob.geofence.domain.port.out.UserActionTokenPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.UserActionTokenPersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for one-time user action tokens.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class UserActionTokenPersistenceAdapter implements UserActionTokenPersistencePort {

    private final UserActionTokenJpaRepository user_action_token_jpa_repository;
    private final UserActionTokenPersistenceMapper user_action_token_persistence_mapper;

    public UserActionTokenPersistenceAdapter(
            UserActionTokenJpaRepository user_action_token_jpa_repository,
            UserActionTokenPersistenceMapper user_action_token_persistence_mapper
    ) {
        this.user_action_token_jpa_repository = user_action_token_jpa_repository;
        this.user_action_token_persistence_mapper = user_action_token_persistence_mapper;
    }

    @Override
    public UserActionToken save(UserActionToken token) {
        return user_action_token_persistence_mapper.toDomain(
                user_action_token_jpa_repository.save(user_action_token_persistence_mapper.toEntity(token))
        );
    }

    @Override
    public Optional<UserActionToken> findByHashAndType(String token_hash, UserActionTokenType token_type) {
        return user_action_token_jpa_repository.findByTokenHashAndTokenType(token_hash, token_type)
                .map(user_action_token_persistence_mapper::toDomain);
    }

    @Override
    public void deleteByUserIdAndType(UUID user_id, UserActionTokenType token_type) {
        user_action_token_jpa_repository.deleteByUserIdAndTokenType(user_id, token_type);
    }
}
