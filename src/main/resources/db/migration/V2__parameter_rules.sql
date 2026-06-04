-- =============================================================================
-- V2: alert/configuration rules attached to object parameters.
--   STRING     -> possible_values (1..*)
--   NUMERIC    -> simple_threshold_rules | dynamic_threshold_rules (+ time_slots) | trend_rules (0..1, exclusive)
--   GEOSPATIAL -> circle_zone_rules | polygon_zone_rules | predefined_routes (0..1 each)
-- Geometry columns use PostGIS (SRID 4326 / WGS84).
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS postgis;

-- ---------------------------------------------------------------------------
-- STRING: possible values
-- ---------------------------------------------------------------------------
CREATE TABLE possible_values (
    id                  UUID PRIMARY KEY,
    string_parameter_id UUID         NOT NULL,
    string_value        VARCHAR(100) NOT NULL,
    value_normalized    VARCHAR(100) NOT NULL,
    triggers_alert      BOOLEAN      NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_possible_values_param FOREIGN KEY (string_parameter_id)
        REFERENCES string_parameters (id) ON DELETE CASCADE,
    CONSTRAINT uq_possible_values_param_value UNIQUE (string_parameter_id, value_normalized)
);

CREATE INDEX idx_possible_values_param ON possible_values (string_parameter_id);

-- ---------------------------------------------------------------------------
-- NUMERIC: simple threshold
-- ---------------------------------------------------------------------------
CREATE TABLE simple_threshold_rules (
    id                   UUID PRIMARY KEY,
    numeric_parameter_id UUID        NOT NULL UNIQUE,
    min_threshold        NUMERIC(38,6),
    max_threshold        NUMERIC(38,6),
    alert_if_below       BOOLEAN     NOT NULL,
    alert_if_above       BOOLEAN     NOT NULL,
    created_at           TIMESTAMPTZ NOT NULL,
    updated_at           TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_simple_threshold_param FOREIGN KEY (numeric_parameter_id)
        REFERENCES numeric_parameters (id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------------
-- NUMERIC: dynamic threshold + time slots
-- ---------------------------------------------------------------------------
CREATE TABLE dynamic_threshold_rules (
    id                   UUID PRIMARY KEY,
    numeric_parameter_id UUID        NOT NULL UNIQUE,
    created_at           TIMESTAMPTZ NOT NULL,
    updated_at           TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_dynamic_threshold_param FOREIGN KEY (numeric_parameter_id)
        REFERENCES numeric_parameters (id) ON DELETE CASCADE
);

CREATE TABLE time_slots (
    id              UUID PRIMARY KEY,
    dynamic_rule_id UUID        NOT NULL,
    start_time      TIME        NOT NULL,
    end_time        TIME        NOT NULL,
    min_threshold   NUMERIC(38,6),
    max_threshold   NUMERIC(38,6),
    alert_if_below  BOOLEAN     NOT NULL,
    alert_if_above  BOOLEAN     NOT NULL,
    CONSTRAINT fk_time_slots_rule FOREIGN KEY (dynamic_rule_id)
        REFERENCES dynamic_threshold_rules (id) ON DELETE CASCADE
);

CREATE INDEX idx_time_slots_rule ON time_slots (dynamic_rule_id);

-- ---------------------------------------------------------------------------
-- NUMERIC: trend
-- ---------------------------------------------------------------------------
CREATE TABLE trend_rules (
    id                   UUID PRIMARY KEY,
    numeric_parameter_id UUID          NOT NULL UNIQUE,
    trend_type           VARCHAR(20)   NOT NULL,
    percentage           NUMERIC(38,6) NOT NULL,
    duration_minutes     INTEGER       NOT NULL,
    created_at           TIMESTAMPTZ   NOT NULL,
    updated_at           TIMESTAMPTZ   NOT NULL,
    CONSTRAINT fk_trend_param FOREIGN KEY (numeric_parameter_id)
        REFERENCES numeric_parameters (id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------------
-- GEOSPATIAL: circle zone
-- ---------------------------------------------------------------------------
CREATE TABLE circle_zone_rules (
    id                      UUID PRIMARY KEY,
    geospatial_parameter_id UUID                     NOT NULL UNIQUE,
    radius_meters           INTEGER                  NOT NULL,
    zone_rule_type          VARCHAR(20)              NOT NULL,
    center                  GEOMETRY(Point, 4326)    NOT NULL,
    created_at              TIMESTAMPTZ              NOT NULL,
    updated_at              TIMESTAMPTZ              NOT NULL,
    CONSTRAINT fk_circle_zone_param FOREIGN KEY (geospatial_parameter_id)
        REFERENCES geospatial_parameters (id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------------
-- GEOSPATIAL: polygon zone
-- ---------------------------------------------------------------------------
CREATE TABLE polygon_zone_rules (
    id                      UUID PRIMARY KEY,
    geospatial_parameter_id UUID                     NOT NULL UNIQUE,
    zone_rule_type          VARCHAR(20)              NOT NULL,
    geom                    GEOMETRY(Polygon, 4326)  NOT NULL,
    created_at              TIMESTAMPTZ              NOT NULL,
    updated_at              TIMESTAMPTZ              NOT NULL,
    CONSTRAINT fk_polygon_zone_param FOREIGN KEY (geospatial_parameter_id)
        REFERENCES geospatial_parameters (id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------------
-- GEOSPATIAL: predefined route
-- ---------------------------------------------------------------------------
CREATE TABLE predefined_routes (
    id                      UUID PRIMARY KEY,
    geospatial_parameter_id UUID                        NOT NULL UNIQUE,
    name                    VARCHAR(100)                NOT NULL,
    tolerance_meters        INTEGER                     NOT NULL,
    active                  BOOLEAN                     NOT NULL,
    geom                    GEOMETRY(LineString, 4326)  NOT NULL,
    created_at              TIMESTAMPTZ                 NOT NULL,
    updated_at              TIMESTAMPTZ                 NOT NULL,
    CONSTRAINT fk_predefined_route_param FOREIGN KEY (geospatial_parameter_id)
        REFERENCES geospatial_parameters (id) ON DELETE CASCADE
);
