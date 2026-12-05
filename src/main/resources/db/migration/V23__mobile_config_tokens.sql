-- L8.2 / L8.3: lossless QR hand-off through a short-lived configuration token.
--
-- Rationale: the QR used to carry the whole `geofence-mobile-config` JSON. That
-- payload grows with every mapped parameter, and a QR code cannot be made
-- arbitrarily dense without becoming unreadable by a phone camera. Capping the
-- payload produced two bad outcomes: a silently truncated configuration (losing
-- parameters and the imposed interval) or an error with no way to configure the
-- phone at all.
--
-- The fix is to stop self-carrying the payload. The QR now carries a short
-- pointer URL (`.../v1/config-mobile/{token}`) that the mobile app exchanges for
-- the full, current payload. The interval and the parameter mappings therefore
-- survive byte for byte, and they stay editable on the platform side until the
-- token expires or is revoked.
--
-- Security model:
--   * only the SHA-256 hash of the token is stored, never the raw value, so a
--     database leak does not yield usable configuration links;
--   * tokens always expire, and can be revoked explicitly (`revoked_at`);
--   * a token is bound to one object and one device — it cannot be replayed
--     against another object;
--   * a token is not single-use: re-scanning after reinstalling the app must
--     keep working within its validity window. `use_count` / `last_used_at`
--     exist for diagnostics, not for enforcement.

CREATE TABLE IF NOT EXISTS mobile_config_tokens (
    id           UUID PRIMARY KEY,
    object_id    UUID         NOT NULL,
    device_id    UUID         NOT NULL,
    token_hash   VARCHAR(128) NOT NULL,
    expires_at   TIMESTAMPTZ  NOT NULL,
    revoked_at   TIMESTAMPTZ,
    last_used_at TIMESTAMPTZ,
    use_count    BIGINT       NOT NULL DEFAULT 0,
    created_by   UUID,
    created_at   TIMESTAMPTZ  NOT NULL
);

-- One row per raw token. Lookup happens on every public resolution, so the
-- index is unique on the hash alone (no composite with object_id).
CREATE UNIQUE INDEX IF NOT EXISTS uq_mobile_config_tokens_hash
    ON mobile_config_tokens (token_hash);

CREATE INDEX IF NOT EXISTS idx_mobile_config_tokens_object_id
    ON mobile_config_tokens (object_id);

CREATE INDEX IF NOT EXISTS idx_mobile_config_tokens_device_id
    ON mobile_config_tokens (device_id);

COMMENT ON TABLE mobile_config_tokens IS
    'Short-lived tokens embedded in mobile pairing QR codes. The QR carries a pointer URL, not the payload, so no parameter or interval can be lost to QR density limits.';

COMMENT ON COLUMN mobile_config_tokens.token_hash IS
    'SHA-256 hex digest of the raw token. The raw value only ever leaves the server inside the QR image.';

COMMENT ON COLUMN mobile_config_tokens.expires_at IS
    'Hard validity limit. Past this instant the public endpoint answers 410 Gone.';

COMMENT ON COLUMN mobile_config_tokens.revoked_at IS
    'Explicit revocation (key regeneration, device change). Independent from expiry.';

COMMENT ON COLUMN mobile_config_tokens.use_count IS
    'Number of successful payload resolutions, for diagnostics only.';
