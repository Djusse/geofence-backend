-- V1 façade support: user preferences, personal platform link, device API keys,
-- optional object metadata for frontend ObjetSurveille fields.

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS locale              VARCHAR(10)  DEFAULT 'fr',
    ADD COLUMN IF NOT EXISTS timezone            VARCHAR(64)  DEFAULT 'Europe/Paris',
    ADD COLUMN IF NOT EXISTS email_notifications BOOLEAN      DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS daily_summary       BOOLEAN      DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS theme               VARCHAR(16)  DEFAULT 'auto',
    ADD COLUMN IF NOT EXISTS personal_platform_id UUID;

CREATE INDEX IF NOT EXISTS idx_users_personal_platform_id ON users (personal_platform_id);

ALTER TABLE devices
    ADD COLUMN IF NOT EXISTS api_key VARCHAR(64);

CREATE UNIQUE INDEX IF NOT EXISTS uq_devices_api_key ON devices (api_key) WHERE api_key IS NOT NULL;

ALTER TABLE platform_objects
    ADD COLUMN IF NOT EXISTS description VARCHAR(1024),
    ADD COLUMN IF NOT EXISTS object_type   VARCHAR(128);
