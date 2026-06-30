package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for SuperAdmin magic-link nonces.
 *
 * <p>PostgreSQL is the source of truth for nonce persistence.
 * Redis acts as a fast read-through cache. If Redis loses the nonce
 * (restart, eviction), the service rehydrates it from this table.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-30
 */
@Entity
@Table(name = "admin_magic_link_nonces")
public class AdminMagicLinkNonceEntity {

    @Id
    @Column(name = "nonce", nullable = false, updatable = false, length = 64)
    private String nonce;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked", nullable = false)
    private boolean revoked = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public String getNonce() { return nonce; }
    public void setNonce(String nonce) { this.nonce = nonce; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public boolean isRevoked() { return revoked; }
    public void setRevoked(boolean revoked) { this.revoked = revoked; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
