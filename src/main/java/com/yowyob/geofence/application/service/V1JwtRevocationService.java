package com.yowyob.geofence.application.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory JWT revocation list keyed by token id until natural expiry.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class V1JwtRevocationService {

    private final Map<String, Instant> revoked_until = new ConcurrentHashMap<>();

    public void revoke(String token_id, Instant expires_at) {
        if (token_id == null || token_id.isBlank() || expires_at == null) {
            return;
        }
        revoked_until.put(token_id, expires_at);
    }

    public boolean isRevoked(String token_id) {
        if (token_id == null || token_id.isBlank()) {
            return false;
        }
        Instant expires_at = revoked_until.get(token_id);
        if (expires_at == null) {
            return false;
        }
        if (Instant.now().isAfter(expires_at)) {
            revoked_until.remove(token_id);
            return false;
        }
        return true;
    }
}
