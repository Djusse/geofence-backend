package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.UserActionToken;
import com.yowyob.geofence.domain.model.UserActionTokenType;

import java.util.Optional;
import java.util.UUID;

/**
 * Persists one-time user action tokens.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface UserActionTokenPersistencePort {

    UserActionToken save(UserActionToken token);

    Optional<UserActionToken> findByHashAndType(String token_hash, UserActionTokenType token_type);

    void deleteByUserIdAndType(UUID user_id, UserActionTokenType token_type);
}
