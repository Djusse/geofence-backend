-- Webhook delivery history for platform admin dashboard.

CREATE TABLE webhook_deliveries (
    id            UUID PRIMARY KEY,
    platform_id   UUID         NOT NULL,
    alert_id      UUID,
    statut        VARCHAR(16)  NOT NULL,
    http_code     INTEGER,
    attempt       INTEGER      NOT NULL,
    max_attempts  INTEGER      NOT NULL,
    delivered_at  TIMESTAMPTZ  NOT NULL,
    error_message VARCHAR(512),
    payload_type  VARCHAR(64)  NOT NULL
);

CREATE INDEX idx_webhook_deliveries_platform_delivered
    ON webhook_deliveries (platform_id, delivered_at DESC);
