-- Scheduled reports persisted per user.

CREATE TABLE scheduled_reports (
    id                  UUID PRIMARY KEY,
    user_id             UUID         NOT NULL,
    titre               VARCHAR(255) NOT NULL,
    portee              VARCHAR(64)  NOT NULL,
    frequence           VARCHAR(32)  NOT NULL,
    format              VARCHAR(16)  NOT NULL,
    email_destinataire  VARCHAR(255) NOT NULL,
    est_actif           BOOLEAN      NOT NULL DEFAULT TRUE,
    prochain_envoi_at   TIMESTAMPTZ  NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_scheduled_reports_user ON scheduled_reports (user_id);
