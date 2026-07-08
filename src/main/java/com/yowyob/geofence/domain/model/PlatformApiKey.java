package com.yowyob.geofence.domain.model;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.UUID;

/**
 * Organization-level API key for platform integrations.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class PlatformApiKey {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";

    private final UUID id;
    private final UUID platform_id;
    private final String name;
    private final String api_key;
    private final String partial_key;
    private boolean active;
    private final Instant expire_at;
    private final Instant created_at;
    private Instant revoked_at;

    public PlatformApiKey(
            UUID id,
            UUID platform_id,
            String name,
            String api_key,
            String partial_key,
            boolean active,
            Instant expire_at,
            Instant created_at,
            Instant revoked_at
    ) {
        this.id = id;
        this.platform_id = platform_id;
        this.name = name;
        this.api_key = api_key;
        this.partial_key = partial_key;
        this.active = active;
        this.expire_at = expire_at;
        this.created_at = created_at;
        this.revoked_at = revoked_at;
    }

    public static PlatformApiKey create(UUID platform_id, String name, Instant expire_at) {
        String api_key = generateKey();
        Instant now = Instant.now();
        return new PlatformApiKey(
                UUID.randomUUID(),
                platform_id,
                name,
                api_key,
                maskKey(api_key),
                true,
                expire_at,
                now,
                null
        );
    }

    private static String generateKey() {
        StringBuilder builder = new StringBuilder("gf_org_");
        for (int i = 0; i < 16; i++) {
            builder.append(ALPHABET.charAt(SECURE_RANDOM.nextInt(ALPHABET.length())));
        }
        return builder.toString();
    }

    private static String maskKey(String api_key) {
        if (api_key.length() <= 16) {
            return api_key;
        }
        return api_key.substring(0, 12) + "…" + api_key.substring(api_key.length() - 4);
    }

    public void revoke() {
        this.active = false;
        this.revoked_at = Instant.now();
    }

    public UUID id() { return id; }
    public UUID platform_id() { return platform_id; }
    public String name() { return name; }
    public String api_key() { return api_key; }
    public String partial_key() { return partial_key; }
    public boolean isActive() { return active; }
    public Instant expire_at() { return expire_at; }
    public Instant created_at() { return created_at; }
    public Instant revoked_at() { return revoked_at; }
}
