-- Platform admin: object templates, platform API keys, user suspension reason.

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS suspension_reason VARCHAR(512);

CREATE TABLE object_templates (
    id              UUID PRIMARY KEY,
    platform_id     UUID         NOT NULL,
    name            VARCHAR(255) NOT NULL,
    description     VARCHAR(1024),
    parameter_types TEXT         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_object_templates_platform_id ON object_templates (platform_id);

CREATE TABLE platform_api_keys (
    id           UUID PRIMARY KEY,
    platform_id  UUID         NOT NULL,
    name         VARCHAR(255) NOT NULL,
    api_key      VARCHAR(64)  NOT NULL UNIQUE,
    partial_key  VARCHAR(64)  NOT NULL,
    active       BOOLEAN      NOT NULL,
    expire_at    TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL,
    revoked_at   TIMESTAMPTZ
);

CREATE INDEX idx_platform_api_keys_platform_id ON platform_api_keys (platform_id);
