package com.yowyob.geofence.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Short-lived token resolving to a mobile pairing configuration payload (L8).
 *
 * <p>A pairing QR no longer carries the configuration JSON itself: it carries a
 * short pointer URL ending with this token. The mobile app exchanges the token
 * for the full payload from the platform, so no parameter mapping and no
 * transmission interval can be lost to QR density limits.</p>
 *
 * <p>Only the SHA-256 hex digest of the raw token is persisted
 * ({@code token_hash}). The raw value is produced once, embedded in the QR
 * image, and never stored — a database leak therefore yields no usable link.</p>
 *
 * <p>A token is bound to one object and one device. It is intentionally
 * <em>not</em> single-use: re-scanning the same QR after reinstalling the app
 * must keep working while the token is valid. {@code use_count} and
 * {@code last_used_at} are diagnostics only.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public final class MobileConfigToken {

    /** Default validity window of a newly minted token. */
    public static final Duration DEFAULT_VALIDITY = Duration.ofDays(30);

    /** Shortest accepted validity window, to reject accidental near-zero values. */
    public static final Duration MIN_VALIDITY = Duration.ofMinutes(5);

    /** Longest accepted validity window. */
    public static final Duration MAX_VALIDITY = Duration.ofDays(365);

    private final UUID id;
    private final UUID object_id;
    private final UUID device_id;
    private final String token_hash;
    private final Instant expires_at;
    private Instant revoked_at;
    private Instant last_used_at;
    private long use_count;
    private final UUID created_by;
    private final Instant created_at;

    public MobileConfigToken(
            UUID id,
            UUID object_id,
            UUID device_id,
            String token_hash,
            Instant expires_at,
            Instant revoked_at,
            Instant last_used_at,
            long use_count,
            UUID created_by,
            Instant created_at
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Mobile config token ID cannot be null");
        }
        if (object_id == null) {
            throw new IllegalArgumentException("Object ID cannot be null");
        }
        if (device_id == null) {
            throw new IllegalArgumentException("Device ID cannot be null");
        }
        if (token_hash == null || token_hash.isBlank()) {
            throw new IllegalArgumentException("Token hash cannot be null or empty");
        }
        if (expires_at == null) {
            throw new IllegalArgumentException("Expiration instant cannot be null");
        }
        this.id = id;
        this.object_id = object_id;
        this.device_id = device_id;
        this.token_hash = token_hash;
        this.expires_at = expires_at;
        this.revoked_at = revoked_at;
        this.last_used_at = last_used_at;
        this.use_count = Math.max(0L, use_count);
        this.created_by = created_by;
        this.created_at = created_at;
    }

    /**
     * Creates a token with the default validity window.
     *
     * @param token_hash SHA-256 hex digest of the raw token, never the raw value
     */
    public static MobileConfigToken create(
            UUID object_id,
            UUID device_id,
            String token_hash,
            UUID created_by
    ) {
        return create(object_id, device_id, token_hash, created_by, DEFAULT_VALIDITY);
    }

    public static MobileConfigToken create(
            UUID object_id,
            UUID device_id,
            String token_hash,
            UUID created_by,
            Duration validity
    ) {
        Duration effective = requireSupportedValidity(validity);
        Instant now = Instant.now();
        return new MobileConfigToken(
                UUID.randomUUID(),
                object_id,
                device_id,
                token_hash,
                now.plus(effective),
                null,
                null,
                0L,
                created_by,
                now
        );
    }

    /** Clamps the requested validity into the supported window. */
    public static Duration requireSupportedValidity(Duration validity) {
        if (validity == null || validity.isZero() || validity.isNegative()) {
            return DEFAULT_VALIDITY;
        }
        if (validity.compareTo(MIN_VALIDITY) < 0) {
            return MIN_VALIDITY;
        }
        if (validity.compareTo(MAX_VALIDITY) > 0) {
            return MAX_VALIDITY;
        }
        return validity;
    }

    public UUID id() {
        return id;
    }

    public UUID object_id() {
        return object_id;
    }

    public UUID device_id() {
        return device_id;
    }

    public String token_hash() {
        return token_hash;
    }

    public Instant expires_at() {
        return expires_at;
    }

    public Instant revoked_at() {
        return revoked_at;
    }

    public Instant last_used_at() {
        return last_used_at;
    }

    public long use_count() {
        return use_count;
    }

    public UUID created_by() {
        return created_by;
    }

    public Instant created_at() {
        return created_at;
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expires_at);
    }

    public boolean isRevoked() {
        return revoked_at != null;
    }

    /** A token resolves a payload only while it is neither expired nor revoked. */
    public boolean isUsable() {
        return !isRevoked() && !isExpired();
    }

    /** Explicit revocation, e.g. after an API-key regeneration or a device swap. */
    public void revoke() {
        if (this.revoked_at == null) {
            this.revoked_at = Instant.now();
        }
    }

    /** Records a successful resolution for diagnostics. */
    public void recordUse() {
        this.use_count = this.use_count + 1;
        this.last_used_at = Instant.now();
    }
}
