-- Email verification flag and one-time action tokens for /v1 auth flows.

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE user_action_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    token_type VARCHAR(32)  NOT NULL,
    expires_at TIMESTAMPTZ  NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_user_action_tokens_hash_type ON user_action_tokens (token_hash, token_type);
CREATE INDEX idx_user_action_tokens_user_type ON user_action_tokens (user_id, token_type);
