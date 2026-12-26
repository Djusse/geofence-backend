-- V27 : le superAdmin se connecte désormais par email et mot de passe.
--
-- Son ancien hash n'a jamais servi (accès par lien magique). On pose un marqueur
-- que SuperAdminInitializer remplace, une seule fois au démarrage, par les
-- identifiants de configuration (geofence.super-admin.email / .password).
-- Tant qu'il n'est pas remplacé, aucun mot de passe ne correspond.
UPDATE users
SET password_hash = '{INITIAL}',
    email_verified = TRUE,
    suspended = FALSE,
    updated_at = NOW()
WHERE id = (
    SELECT id FROM users
    WHERE role = 'SUPER_ADMIN' AND active = TRUE
    ORDER BY created_at
    LIMIT 1
);

-- Destinataires d'usine : le domaine geofence.io n'est pas celui de l'application.
UPDATE system_settings SET email_alerte_systeme = 'admin@yowfencer.com'
WHERE email_alerte_systeme = 'ops@geofence.io';
UPDATE system_settings SET email_rapport_journalier = 'admin@yowfencer.com'
WHERE email_rapport_journalier = 'admin@geofence.io';
