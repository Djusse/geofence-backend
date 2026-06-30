-- V19: Remove max_platforms (one developer = one platform by design).
--      Add max_parameters_per_object to subscriptions table.
--      Update subscription_plans seed data to remove platform count references.

-- 1. Drop max_platforms column (no longer meaningful)
ALTER TABLE subscriptions DROP COLUMN IF EXISTS max_platforms;

-- 2. Add max_parameters_per_object to subscriptions
ALTER TABLE subscriptions ADD COLUMN IF NOT EXISTS max_parameters_per_object INTEGER;

-- 3. Back-fill existing INDIVIDUAL subscriptions from their plan defaults.
--    We use max_objects as a proxy heuristic: 2 objects → 2 params, 10 → 5, else 5.
UPDATE subscriptions
SET max_parameters_per_object = CASE
    WHEN max_objects = 2  THEN 2
    WHEN max_objects = 10 THEN 5
    ELSE 5
END
WHERE type = 'INDIVIDUAL' AND max_parameters_per_object IS NULL;

-- 4. Back-fill existing DEVELOPER subscriptions the same way.
UPDATE subscriptions
SET max_parameters_per_object = CASE
    WHEN max_objects_per_platform = 3  THEN 2
    WHEN max_objects_per_platform = 20 THEN 10
    ELSE 5
END
WHERE type = 'DEVELOPER' AND max_parameters_per_object IS NULL;

-- 5. Fix subscription_plans seed: remove misleading "X plateformes" feature strings.
UPDATE subscription_plans
SET fonctionnalites = '["1 plateforme", "3 objets par plateforme", "2 paramètres par objet", "Webhooks", "Historique 30 jours"]'
WHERE id = 'plan-plateforme-gratuit';

UPDATE subscription_plans
SET fonctionnalites = '["1 plateforme", "20 objets par plateforme", "10 paramètres par objet", "Clés API plateforme", "Historique 365 jours", "Support par email"]'
WHERE id = 'plan-plateforme-business';

UPDATE subscription_plans
SET fonctionnalites = '["1 plateforme", "Objets illimités", "Paramètres illimités", "Clés API plateforme", "Historique illimité", "Support prioritaire dédié", "SLA garanti"]'
WHERE id = 'plan-plateforme-enterprise';
