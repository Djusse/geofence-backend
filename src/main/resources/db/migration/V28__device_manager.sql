-- Gestionnaire de capteurs : ajouter un nouveau type de capteur sans toucher au code.
--   connecteur = comment joindre l'API d'un fabricant (ou recevoir ses envois)
--   modèle     = ce que mesure un type de capteur et où lire chaque valeur
--   capteur    = un boîtier réel, avec son code d'activation

CREATE TABLE device_connectors (
    id                    UUID PRIMARY KEY,
    name                  VARCHAR(120)  NOT NULL,
    mode                  VARCHAR(8)    NOT NULL,
    base_url              VARCHAR(500),
    settings              TEXT          NOT NULL,
    -- Identifiants du fabricant, chiffrés par l'application (jamais en clair ici).
    auth_encrypted        TEXT          NOT NULL,
    poll_interval_seconds INTEGER       NOT NULL,
    active                BOOLEAN       NOT NULL DEFAULT TRUE,
    reception_token       VARCHAR(64)   NOT NULL,
    last_sync_at          TIMESTAMPTZ,
    last_error            VARCHAR(500),
    consecutive_failures  INTEGER       NOT NULL DEFAULT 0,
    next_poll_at          TIMESTAMPTZ   NOT NULL,
    created_at            TIMESTAMPTZ   NOT NULL,
    updated_at            TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_device_connectors_mode CHECK (mode IN ('PULL', 'PUSH')),
    CONSTRAINT uq_device_connectors_token UNIQUE (reception_token)
);

CREATE TABLE device_models (
    id           UUID PRIMARY KEY,
    connector_id UUID          NOT NULL REFERENCES device_connectors (id),
    name         VARCHAR(120)  NOT NULL,
    manufacturer VARCHAR(120),
    measures     TEXT          NOT NULL,
    battery_path VARCHAR(255),
    created_at   TIMESTAMPTZ   NOT NULL,
    updated_at   TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_device_models_connector ON device_models (connector_id);

CREATE TABLE managed_devices (
    id              UUID PRIMARY KEY,
    model_id        UUID          NOT NULL REFERENCES device_models (id),
    external_id     VARCHAR(190)  NOT NULL,
    label           VARCHAR(190),
    activation_code VARCHAR(32)   NOT NULL,
    enabled         BOOLEAN       NOT NULL DEFAULT TRUE,
    -- Supprimer l'objet libère le capteur : son code redevient utilisable.
    object_id       UUID REFERENCES platform_objects (id) ON DELETE SET NULL,
    parameter_ids   TEXT          NOT NULL DEFAULT '{}',
    activated_at    TIMESTAMPTZ,
    released_at     TIMESTAMPTZ,
    last_contact_at TIMESTAMPTZ,
    last_measure_at TIMESTAMPTZ,
    battery         INTEGER,
    last_error      VARCHAR(500),
    created_at      TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uq_managed_devices_code UNIQUE (activation_code),
    CONSTRAINT uq_managed_devices_external UNIQUE (model_id, external_id),
    CONSTRAINT uq_managed_devices_object UNIQUE (object_id)
);
