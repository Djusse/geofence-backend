-- ============================================================================
-- V14: Parameter Configurations
-- ============================================================================
-- Add configuration storage for parameters: rules, units, descriptions, etc.
-- Author: Geofence Team
-- Date: 2026-06-09
-- ============================================================================

-- Add common fields to all parameters
ALTER TABLE object_parameters
ADD COLUMN IF NOT EXISTS description TEXT,
ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;

-- Add numeric parameter specific fields
ALTER TABLE object_parameters
ADD COLUMN IF NOT EXISTS unit VARCHAR(50);

-- ============================================================================
-- Numeric Parameter Alert Rules
-- ============================================================================

CREATE TABLE IF NOT EXISTS numeric_alert_rule (
    id UUID PRIMARY KEY,
    parameter_id UUID NOT NULL REFERENCES object_parameters(id) ON DELETE CASCADE,
    rule_type VARCHAR(50) NOT NULL CHECK (rule_type IN ('SEUIL_SIMPLE', 'SEUIL_DYNAMIQUE', 'TENDANCE')),
    severity VARCHAR(50) NOT NULL DEFAULT 'avertissement' CHECK (severity IN ('avertissement', 'critique')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    
    -- Simple threshold fields
    direction VARCHAR(20) CHECK (direction IN ('min', 'max', 'hausse', 'baisse', 'variation')),
    threshold_value DECIMAL(20, 6),
    
    -- Trend rule fields
    delta_value DECIMAL(20, 6),
    window_seconds INTEGER,
    
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_numeric_alert_rule_parameter ON numeric_alert_rule(parameter_id);
CREATE INDEX IF NOT EXISTS idx_numeric_alert_rule_type ON numeric_alert_rule(rule_type);

-- ============================================================================
-- Dynamic Threshold Time Ranges
-- ============================================================================

CREATE TABLE IF NOT EXISTS dynamic_threshold_time_range (
    id UUID PRIMARY KEY,
    rule_id UUID NOT NULL REFERENCES numeric_alert_rule(id) ON DELETE CASCADE,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    min_value DECIMAL(20, 6),
    max_value DECIMAL(20, 6),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_dynamic_threshold_rule ON dynamic_threshold_time_range(rule_id);

-- ============================================================================
-- String Parameter Configuration
-- ============================================================================

CREATE TABLE IF NOT EXISTS string_parameter_config (
    parameter_id UUID PRIMARY KEY REFERENCES object_parameters(id) ON DELETE CASCADE,
    allowed_values JSONB NOT NULL DEFAULT '[]'::jsonb,
    alert_triggering_values JSONB NOT NULL DEFAULT '[]'::jsonb,
    severity VARCHAR(50) NOT NULL DEFAULT 'avertissement' CHECK (severity IN ('avertissement', 'critique')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- Geospatial Parameter Configuration
-- ============================================================================

CREATE TABLE IF NOT EXISTS geospatial_parameter_config (
    parameter_id UUID PRIMARY KEY REFERENCES object_parameters(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Circular zones
CREATE TABLE IF NOT EXISTS geospatial_circular_zone (
    id UUID PRIMARY KEY,
    parameter_id UUID NOT NULL REFERENCES object_parameters(id) ON DELETE CASCADE,
    name VARCHAR(255),
    center_lat DECIMAL(10, 8) NOT NULL,
    center_lng DECIMAL(11, 8) NOT NULL,
    radius_meters DECIMAL(12, 2) NOT NULL,
    rule_type VARCHAR(50) NOT NULL CHECK (rule_type IN ('ENTREE', 'SORTIE')),
    severity VARCHAR(50) NOT NULL DEFAULT 'avertissement' CHECK (severity IN ('avertissement', 'critique')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_geospatial_circular_zone_parameter ON geospatial_circular_zone(parameter_id);

-- Polygon zones
CREATE TABLE IF NOT EXISTS geospatial_polygon_zone (
    id UUID PRIMARY KEY,
    parameter_id UUID NOT NULL REFERENCES object_parameters(id) ON DELETE CASCADE,
    name VARCHAR(255),
    coordinates JSONB NOT NULL, -- Array of [lat, lng] points
    rule_type VARCHAR(50) NOT NULL CHECK (rule_type IN ('ENTREE', 'SORTIE')),
    severity VARCHAR(50) NOT NULL DEFAULT 'avertissement' CHECK (severity IN ('avertissement', 'critique')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_geospatial_polygon_zone_parameter ON geospatial_polygon_zone(parameter_id);

-- Predefined paths
CREATE TABLE IF NOT EXISTS geospatial_predefined_path (
    id UUID PRIMARY KEY,
    parameter_id UUID NOT NULL REFERENCES object_parameters(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    coordinates JSONB NOT NULL, -- Array of [lat, lng] points defining the path
    tolerance_meters DECIMAL(12, 2) NOT NULL,
    severity VARCHAR(50) NOT NULL DEFAULT 'avertissement' CHECK (severity IN ('avertissement', 'critique')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_geospatial_predefined_path_parameter ON geospatial_predefined_path(parameter_id);

-- ============================================================================
-- Comments
-- ============================================================================

COMMENT ON TABLE numeric_alert_rule IS 'Alert rules for numeric parameters (thresholds, trends)';
COMMENT ON TABLE dynamic_threshold_time_range IS 'Time-based threshold ranges for dynamic rules';
COMMENT ON TABLE string_parameter_config IS 'Configuration for string parameters (allowed/triggering values)';
COMMENT ON TABLE geospatial_parameter_config IS 'Base configuration for geospatial parameters';
COMMENT ON TABLE geospatial_circular_zone IS 'Circular geofence zones';
COMMENT ON TABLE geospatial_polygon_zone IS 'Polygon geofence zones';
COMMENT ON TABLE geospatial_predefined_path IS 'Predefined paths with tolerance corridors';
