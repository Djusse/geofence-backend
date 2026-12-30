-- A subscription stored the price of its plan but not the currency: revenue counted every amount as euros,
-- including FCFA and dollar plans. NULL = unknown (subscription that matches no plan of the catalog).
ALTER TABLE subscriptions ADD COLUMN IF NOT EXISTS currency VARCHAR(10);

UPDATE subscriptions s
SET currency = p.devise
FROM (
    SELECT DISTINCT ON (lower(nom), lower(type_plan)) lower(nom) AS nom, lower(type_plan) AS type_plan, upper(devise) AS devise
    FROM subscription_plans
    ORDER BY lower(nom), lower(type_plan), est_actif DESC, created_at
) p
WHERE s.currency IS NULL
  AND p.nom = lower(trim(s.name))
  AND p.type_plan = CASE s.type WHEN 'DEVELOPER' THEN 'plateforme' ELSE 'particulier' END;
