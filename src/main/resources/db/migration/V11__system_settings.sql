-- Singleton system-wide settings for SuperAdmin (/v1/admin/parametres).

CREATE TABLE system_settings (
    id                              SMALLINT     PRIMARY KEY CHECK (id = 1),
    seuil_alertes_par_jour_global   INTEGER      NOT NULL,
    seuil_mesures_par_minute_global INTEGER      NOT NULL,
    mode_maintenance                BOOLEAN      NOT NULL DEFAULT FALSE,
    message_maintenance_fr          VARCHAR(512) NOT NULL,
    message_maintenance_en          VARCHAR(512) NOT NULL,
    email_alerte_systeme            VARCHAR(255) NOT NULL,
    email_rapport_journalier        VARCHAR(255) NOT NULL,
    envoyer_rapport_journalier      BOOLEAN      NOT NULL DEFAULT TRUE,
    retention_donnees_defaut_jours  INTEGER      NOT NULL,
    retention_logs_jours            INTEGER      NOT NULL,
    updated_at                      TIMESTAMPTZ  NOT NULL
);

INSERT INTO system_settings (
    id,
    seuil_alertes_par_jour_global,
    seuil_mesures_par_minute_global,
    mode_maintenance,
    message_maintenance_fr,
    message_maintenance_en,
    email_alerte_systeme,
    email_rapport_journalier,
    envoyer_rapport_journalier,
    retention_donnees_defaut_jours,
    retention_logs_jours,
    updated_at
) VALUES (
    1,
    10000,
    50000,
    FALSE,
    'Maintenance en cours.',
    'Maintenance in progress.',
    'ops@geofence.io',
    'admin@geofence.io',
    TRUE,
    90,
    30,
    NOW()
);
