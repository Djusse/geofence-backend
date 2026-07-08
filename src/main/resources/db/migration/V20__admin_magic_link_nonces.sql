-- Persistent storage for SuperAdmin magic-link nonces.
--
-- Redis is used as a fast cache, but PostgreSQL is the source of truth.
-- This ensures that magic links survive Redis restarts and backend restarts.
-- A nonce is only invalidated by an explicit revocation (DELETE /v1/admin/magic-link).
-- For permanent links (ttlMinutes = -1), expires_at is set to 2999-12-31.

CREATE TABLE admin_magic_link_nonces (
    nonce       VARCHAR(64)  PRIMARY KEY,
    user_id     UUID         NOT NULL,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_admin_nonces_user   ON admin_magic_link_nonces (user_id);
CREATE INDEX idx_admin_nonces_active ON admin_magic_link_nonces (revoked, expires_at);
