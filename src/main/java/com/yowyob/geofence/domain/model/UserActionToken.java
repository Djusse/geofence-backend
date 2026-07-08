package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One-time token for email verification or password reset.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class UserActionToken {

    private final UUID id;
    private final UUID user_id;
    private final String token_hash;
    private final UserActionTokenType token_type;
    private final Instant expires_at;
    private Instant used_at;
    private final Instant created_at;

    public UserActionToken(
            UUID id,
            UUID user_id,
            String token_hash,
            UserActionTokenType token_type,
            Instant expires_at,
            Instant used_at,
            Instant created_at
    ) {
        this.id = id;
        this.user_id = user_id;
        this.token_hash = token_hash;
        this.token_type = token_type;
        this.expires_at = expires_at;
        this.used_at = used_at;
        this.created_at = created_at;
    }

    public static UserActionToken create(UUID user_id, String token_hash, UserActionTokenType token_type, Instant expires_at) {
        Instant now = Instant.now();
        return new UserActionToken(UUID.randomUUID(), user_id, token_hash, token_type, expires_at, null, now);
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return user_id;
    }

    public String tokenHash() {
        return token_hash;
    }

    public UserActionTokenType tokenType() {
        return token_type;
    }

    public Instant expiresAt() {
        return expires_at;
    }

    public Instant usedAt() {
        return used_at;
    }

    public Instant createdAt() {
        return created_at;
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expires_at);
    }

    public boolean isUsed() {
        return used_at != null;
    }

    public void markUsed() {
        this.used_at = Instant.now();
    }
}
