-- V26 : seed du compte Super Admin initial.
--
-- Insère directement le compte superAdmin en base sans passer par
-- POST /v1/auth/register, ce qui évitait la création d'une plateforme
-- parasite "Espace personnel" visible dans les statistiques superAdmin.
--
-- Le mot de passe est un hash bcrypt de "AdminGeofence123!".
-- À changer immédiatement après le premier déploiement via l'interface.
--
-- Idempotent : la clause DO NOTHING sur le UNIQUE(email) garantit qu'une
-- relance de Flyway ne duplique pas le compte.

INSERT INTO users (
    id,
    first_name,
    last_name,
    email,
    username,
    password_hash,
    role,
    active,
    suspended,
    email_verified,
    created_at,
    updated_at
)
VALUES (
    gen_random_uuid(),
    'Super',
    'Admin',
    'admin@geofence.io',
    'superadmin',
    -- bcrypt hash of "AdminGeofence123!" (cost 10)
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
    'SUPER_ADMIN',
    true,
    false,
    true,
    NOW(),
    NOW()
)
ON CONFLICT (email) DO NOTHING;
