-- =============================================================================
-- V3: measurement time series + alerts + debounce state.
--   parameter_measurements -> every reading received from devices (history)
--   alerts                 -> alerts raised when a rule is violated (consumable)
--   alert_states           -> OK/VIOLATED state per (parameter, rule type) for debounce
-- Geometry columns use PostGIS (SRID 4326 / WGS84).
-- =============================================================================

-- ---------------------------------------------------------------------------
-- Measurement history
-- ---------------------------------------------------------------------------
CREATE TABLE parameter_measurements (
    id             UUID PRIMARY KEY,
    parameter_id   UUID                  NOT NULL,
    parameter_type VARCHAR(20)           NOT NULL,
    numeric_value  NUMERIC(38,6),
    string_value   VARCHAR(255),
    geo_point      GEOMETRY(Point, 4326),
    raw_json       TEXT,
    recorded_at    TIMESTAMPTZ           NOT NULL,
    CONSTRAINT fk_measurement_param FOREIGN KEY (parameter_id)
        REFERENCES object_parameters (id) ON DELETE CASCADE
);

CREATE INDEX idx_measurements_param_time ON parameter_measurements (parameter_id, recorded_at DESC);
CREATE INDEX idx_measurements_geom ON parameter_measurements USING GIST (geo_point);

-- ---------------------------------------------------------------------------
-- Alerts
-- ---------------------------------------------------------------------------
CREATE TABLE alerts (
    id                   UUID PRIMARY KEY,
    object_id            UUID         NOT NULL,
    external_identifier  UUID,
    parameter_id         UUID         NOT NULL,
    parameter_name       VARCHAR(255) NOT NULL,
    parameter_type       VARCHAR(20)  NOT NULL,
    platform_id          UUID,
    owner_user_id        UUID,
    owner_type           VARCHAR(20),
    rule_type            VARCHAR(30)  NOT NULL,
    severity             VARCHAR(20)  NOT NULL,
    triggering_value     VARCHAR(255),
    message              VARCHAR(500) NOT NULL,
    status               VARCHAR(20)  NOT NULL DEFAULT 'UNREAD',
    notification_channel VARCHAR(20)  NOT NULL DEFAULT 'NONE',
    notification_status  VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    delivery_attempts    INTEGER      NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ  NOT NULL,
    read_at              TIMESTAMPTZ,
    notified_at          TIMESTAMPTZ,
    CONSTRAINT fk_alert_object FOREIGN KEY (object_id)
        REFERENCES platform_objects (id) ON DELETE CASCADE,
    CONSTRAINT fk_alert_param FOREIGN KEY (parameter_id)
        REFERENCES object_parameters (id) ON DELETE CASCADE
);

CREATE INDEX idx_alerts_platform   ON alerts (platform_id, status, created_at DESC);
CREATE INDEX idx_alerts_owner      ON alerts (owner_user_id, status, created_at DESC);
CREATE INDEX idx_alerts_object     ON alerts (object_id, created_at DESC);
CREATE INDEX idx_alerts_parameter  ON alerts (parameter_id, created_at DESC);
CREATE INDEX idx_alerts_notif      ON alerts (notification_status);

-- ---------------------------------------------------------------------------
-- Debounce state
-- ---------------------------------------------------------------------------
CREATE TABLE alert_states (
    parameter_id  UUID        NOT NULL,
    rule_type     VARCHAR(30) NOT NULL,
    current_state VARCHAR(20) NOT NULL,
    changed_at    TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (parameter_id, rule_type),
    CONSTRAINT fk_alert_state_param FOREIGN KEY (parameter_id)
        REFERENCES object_parameters (id) ON DELETE CASCADE
);
