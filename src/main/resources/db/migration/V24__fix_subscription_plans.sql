-- V24 : correction des limites des plans plateforme.
--
-- Problèmes constatés lors des tests du 2026-12-08 :
--  - Le plan plateforme gratuit avait été réinséré manuellement avec 100 objets
--    (migration de récupération), ce qui le rendait plus généreux que Business.
--  - La valeur correcte selon la migration V13 est 3 objets / 2 paramètres.
--
-- On remet les valeurs de V13 pour garantir la cohérence de l'offre.

UPDATE subscription_plans
SET
    max_objets           = 3,
    max_parametres       = 2,
    max_appareils        = 3,
    retention_jours      = 30,
    max_alertes_par_jour = 50,
    limite_requetes_api  = 60,
    updated_at           = NOW()
WHERE id = 'plan-plateforme-gratuit';

-- Vérification de cohérence : Business doit rester plus généreux que Gratuit.
-- Business : 20 objets / 10 paramètres — déjà correct selon V13.
