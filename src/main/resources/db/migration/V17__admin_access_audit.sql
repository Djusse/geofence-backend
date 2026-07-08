-- Audit trail for SuperAdmin magic-link access attempts.

CREATE TABLE admin_access_audit (
    id          UUID         PRIMARY KEY,
    user_id     UUID         NOT NULL,
    nonce       VARCHAR(64)  NOT NULL,
    accessed_at TIMESTAMPTZ  NOT NULL,
    ip_address  VARCHAR(45),
    user_agent  VARCHAR(512),
    success     BOOLEAN      NOT NULL
);

CREATE INDEX idx_admin_access_audit_user
    ON admin_access_audit (user_id, accessed_at DESC);
