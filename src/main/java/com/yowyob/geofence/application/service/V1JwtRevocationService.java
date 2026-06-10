package com.yowyob.geofence.application.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Redis-backed JWT revocation list keyed by token id until natural expiry.
 * Tokens are stored with TTL matching their expiration time.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 * @updated 2026-06-09 - Migrated from in-memory to Redis storage for multi-instance support
 */
@Component
public class V1JwtRevocationService {

    private static final String KEY_PREFIX = "jwt:revoked:";
    private final RedisTemplate<String, String> redisTemplate;

    public V1JwtRevocationService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void revoke(String token_id, Instant expires_at) {
        if (token_id == null || token_id.isBlank() || expires_at == null) {
            return;
        }
        long ttl = Duration.between(Instant.now(), expires_at).toSeconds();
        if (ttl <= 0) {
            // Token already expired, no need to store
            return;
        }
        String key = KEY_PREFIX + token_id;
        redisTemplate.opsForValue().set(key, "1", ttl, TimeUnit.SECONDS);
    }

    public boolean isRevoked(String token_id) {
        if (token_id == null || token_id.isBlank()) {
            return false;
        }
        String key = KEY_PREFIX + token_id;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
}
