-- V25 : support de plusieurs zones cercle / polygone par paramètre géospatial.
--
-- La contrainte UNIQUE(geospatial_parameter_id) sur circle_zone_rules et
-- polygon_zone_rules limitait chaque paramètre à un seul cercle et un seul
-- polygone. Cette migration :
--   1. Supprime les contraintes UNIQUE sur geospatial_parameter_id.
--   2. Ajoute un champ optionnel `name` pour identifier chaque zone.
-- Les données existantes ne sont pas affectées.

-- circle_zone_rules
ALTER TABLE circle_zone_rules
    DROP CONSTRAINT IF EXISTS circle_zone_rules_geospatial_parameter_id_key;

ALTER TABLE circle_zone_rules
    ADD COLUMN IF NOT EXISTS name VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_circle_zone_rules_param
    ON circle_zone_rules (geospatial_parameter_id);

-- polygon_zone_rules
ALTER TABLE polygon_zone_rules
    DROP CONSTRAINT IF EXISTS polygon_zone_rules_geospatial_parameter_id_key;

ALTER TABLE polygon_zone_rules
    ADD COLUMN IF NOT EXISTS name VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_polygon_zone_rules_param
    ON polygon_zone_rules (geospatial_parameter_id);
