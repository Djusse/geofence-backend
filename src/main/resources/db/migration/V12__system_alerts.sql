-- System-level alerts raised for SuperAdmin when platform thresholds are exceeded.

CREATE TABLE system_alerts (
    id               UUID PRIMARY KEY,
    alert_type       VARCHAR(64)  NOT NULL,
    message          VARCHAR(500) NOT NULL,
    cible            VARCHAR(255) NOT NULL,
    statut           VARCHAR(20)  NOT NULL,
    current_value    BIGINT       NOT NULL,
    threshold_value  BIGINT       NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    resolved_at      TIMESTAMPTZ,
    last_notified_at TIMESTAMPTZ
);

CREATE INDEX idx_system_alerts_statut_updated ON system_alerts (statut, updated_at DESC);

CREATE UNIQUE INDEX uq_system_alerts_open_type
    ON system_alerts (alert_type)
    WHERE statut = 'ouvert';
