-- V32 : un état d'alerte par zone.
--
-- L'état « en alerte / normal » était commun à toutes les zones d'un même type sur un paramètre :
-- la première zone franchie masquait les suivantes, et une zone respectée relançait l'alerte
-- d'une autre à chaque mesure. La clé comprend maintenant la règle concernée.
--
-- rule_id = identifiant de la zone, ou UUID nul pour les règles uniques par paramètre
-- (seuils, tendance, trajet, valeurs).

ALTER TABLE alert_states
    ADD COLUMN rule_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000';

-- Une seule zone : l'état lui appartient, il est conservé.
UPDATE alert_states s
SET rule_id = z.id
FROM circle_zone_rules z
WHERE s.rule_type = 'CIRCLE_ZONE'
  AND z.geospatial_parameter_id = s.parameter_id
  AND (SELECT COUNT(*) FROM circle_zone_rules o WHERE o.geospatial_parameter_id = s.parameter_id) = 1;

UPDATE alert_states s
SET rule_id = z.id
FROM polygon_zone_rules z
WHERE s.rule_type = 'POLYGON_ZONE'
  AND z.geospatial_parameter_id = s.parameter_id
  AND (SELECT COUNT(*) FROM polygon_zone_rules o WHERE o.geospatial_parameter_id = s.parameter_id) = 1;

-- Plusieurs zones : impossible de savoir laquelle était en alerte, l'état repart de zéro.
DELETE FROM alert_states
WHERE rule_type IN ('CIRCLE_ZONE', 'POLYGON_ZONE')
  AND rule_id = '00000000-0000-0000-0000-000000000000';

ALTER TABLE alert_states DROP CONSTRAINT alert_states_pkey;
ALTER TABLE alert_states ADD PRIMARY KEY (parameter_id, rule_type, rule_id);
