-- Définition des templates d'objets pour la plateforme
CREATE TABLE IF NOT EXISTS object_type_templates (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Définition des types de paramètres associés aux templates
CREATE TABLE IF NOT EXISTS parameter_type_templates (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    template_id UUID NOT NULL REFERENCES object_type_templates(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL, -- 'NUMERIC', 'GEOSPATIAL', 'STRING'
    unit VARCHAR(20),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE (template_id, name)
);

-- Instances concrètes d'objets supervisés par les clients de la plateforme
CREATE TABLE IF NOT EXISTS object_instances (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    template_id UUID NOT NULL REFERENCES object_type_templates(id),
    name VARCHAR(100) NOT NULL,
    user_identifier VARCHAR(100) NOT NULL, -- UUID opaque de l'utilisateur final du client
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Paramètres actifs sur chaque instance d'objet
CREATE TABLE IF NOT EXISTS parameters (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    object_id UUID NOT NULL REFERENCES object_instances(id) ON DELETE CASCADE,
    parameter_type_template_id UUID NOT NULL REFERENCES parameter_type_templates(id),
    name VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL, -- 'NUMERIC', 'GEOSPATIAL', 'STRING'
    unit VARCHAR(20),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    UNIQUE (object_id, parameter_type_template_id)
);

-- Clés d'API associées aux capteurs (devices) des objets
CREATE TABLE IF NOT EXISTS device_api_keys (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    object_id UUID NOT NULL REFERENCES object_instances(id) ON DELETE CASCADE,
    api_key VARCHAR(100) NOT NULL UNIQUE, -- préfixé par 'dev_'
    active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at TIMESTAMPTZ
);

-- Règles d'alertes définies sur les paramètres des objets
CREATE TABLE IF NOT EXISTS alert_rules (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    parameter_id UUID NOT NULL REFERENCES parameters(id) ON DELETE CASCADE,
    type VARCHAR(50) NOT NULL, -- 'SIMPLE_THRESHOLD', 'DYNAMIC_THRESHOLD', 'TREND', 'ZONE', 'PREDEFINED_ROUTE'
    config JSONB NOT NULL, -- Contient les seuils, polygones de zone ou waypoints de trajet
    active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Table des mesures (Hypertable TimescaleDB)
CREATE TABLE IF NOT EXISTS measurements (
    time TIMESTAMPTZ NOT NULL,
    object_id UUID NOT NULL REFERENCES object_instances(id) ON DELETE CASCADE,
    parameter_id UUID NOT NULL REFERENCES parameters(id) ON DELETE CASCADE,
    value_numeric DOUBLE PRECISION,
    value_text TEXT,
    value_geom GEOMETRY(Geometry, 4326), -- PostGIS Geometry (supporte Point, Polygon, etc.)
    metadata JSONB,
    PRIMARY KEY (time, object_id, parameter_id)
);

-- Conversion de la table measurements en Hypertable partitionnée par 1 jour
SELECT create_hypertable('measurements', 'time', chunk_time_interval => INTERVAL '1 day', if_not_exists => TRUE);

-- Indexation optimisée pour les requêtes de séries temporelles
CREATE INDEX IF NOT EXISTS idx_measurements_object_time ON measurements (object_id, time DESC);
CREATE INDEX IF NOT EXISTS idx_measurements_param_time ON measurements (parameter_id, time DESC);
CREATE INDEX IF NOT EXISTS idx_measurements_spatial ON measurements USING GIST (value_geom);

-- Activation de la compression native sur les données de plus de 7 jours
ALTER TABLE measurements SET (
    timescaledb.compress,
    timescaledb.compress_segmentby = 'object_id, parameter_id',
    timescaledb.compress_orderby = 'time DESC'
);
SELECT add_compression_policy('measurements', INTERVAL '7 days', if_not_exists => TRUE);

-- Activation d'une politique de rétention pour nettoyer les données brutes après 1 an
SELECT add_retention_policy('measurements', INTERVAL '365 days', if_not_exists => TRUE);

-- Création d'une vue d'agrégation continue pour les statistiques horaires
CREATE MATERIALIZED VIEW IF NOT EXISTS measurements_hourly
WITH (timescaledb.continuous) AS
SELECT
    time_bucket('1 hour', time) AS bucket,
    object_id,
    parameter_id,
    AVG(value_numeric) AS avg_value,
    MIN(value_numeric) AS min_value,
    MAX(value_numeric) AS max_value,
    COUNT(*) AS sample_count
FROM measurements
WHERE value_numeric IS NOT NULL
GROUP BY bucket, object_id, parameter_id;

-- Politique de rafraîchissement de la vue d'agrégation continue
SELECT add_continuous_aggregate_policy('measurements_hourly',
    start_offset => INTERVAL '3 hours',
    end_offset => INTERVAL '1 hour',
    schedule_interval => INTERVAL '1 hour',
    if_not_exists => TRUE
);

-- Table pour archiver les alertes générées par les règles d'alertes
CREATE TABLE IF NOT EXISTS alerts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    object_id UUID NOT NULL REFERENCES object_instances(id) ON DELETE CASCADE,
    parameter_id UUID NOT NULL REFERENCES parameters(id) ON DELETE CASCADE,
    rule_id UUID NOT NULL REFERENCES alert_rules(id) ON DELETE CASCADE,
    message TEXT NOT NULL,
    triggering_value_numeric DOUBLE PRECISION,
    triggering_value_text TEXT,
    triggering_value_geom GEOMETRY(Geometry, 4326),
    triggered_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_alerts_object_time ON alerts (object_id, triggered_at DESC);
