-- Subscription plans catalog for dynamic management by super-admin.

CREATE TABLE subscription_plans (
    id                      VARCHAR(100) PRIMARY KEY,
    nom                     VARCHAR(100) NOT NULL,
    description             TEXT NOT NULL,
    prix                    DECIMAL(10, 2) NOT NULL,
    devise                  VARCHAR(10) NOT NULL DEFAULT 'EUR',
    periode_facturation     VARCHAR(20) NOT NULL DEFAULT 'mensuel',
    type_plan               VARCHAR(20) NOT NULL, -- 'particulier' ou 'plateforme'
    
    -- Limites du plan (-1 = illimité)
    max_objets              INTEGER NOT NULL,
    max_parametres          INTEGER NOT NULL,
    max_appareils           INTEGER NOT NULL,
    retention_jours         INTEGER NOT NULL,
    max_alertes_par_jour    INTEGER NOT NULL,
    limite_requetes_api     INTEGER NOT NULL,
    
    -- Fonctionnalités (JSON array)
    fonctionnalites         TEXT NOT NULL, -- JSON array comme: ["Objets illimités", "Support prioritaire"]
    
    est_actif               BOOLEAN NOT NULL DEFAULT true,
    est_recommande          BOOLEAN NOT NULL DEFAULT false,
    
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_subscription_plans_type ON subscription_plans(type_plan);
CREATE INDEX idx_subscription_plans_actif ON subscription_plans(est_actif);

-- Seed les 6 plans par défaut (identiques à ceux hardcodés)
INSERT INTO subscription_plans (
    id, nom, description, prix, devise, periode_facturation, type_plan,
    max_objets, max_parametres, max_appareils, retention_jours, max_alertes_par_jour, limite_requetes_api,
    fonctionnalites, est_actif, est_recommande, created_at, updated_at
) VALUES
-- Plans Particulier
(
    'plan-particulier-gratuit',
    'Gratuit',
    'Commencez gratuitement avec 2 objets et 2 paramètres par objet.',
    0.00,
    'EUR',
    'mensuel',
    'particulier',
    2, 2, 2, 30, 20, 30,
    '["2 objets surveillés", "2 paramètres par objet", "Notifications par email", "Historique 30 jours"]',
    true,
    false,
    '2024-01-01T00:00:00Z',
    '2024-01-01T00:00:00Z'
),
(
    'plan-particulier-standard',
    'Standard',
    'Idéal pour un usage personnel avancé avec 10 objets.',
    9.99,
    'EUR',
    'mensuel',
    'particulier',
    10, 5, 10, 90, 200, 120,
    '["10 objets surveillés", "5 paramètres par objet", "Export CSV/JSON", "Support par email"]',
    true,
    true,
    '2024-01-01T00:00:00Z',
    '2024-01-01T00:00:00Z'
),
(
    'plan-particulier-premium',
    'Premium',
    'Objets et paramètres illimités pour une surveillance totale.',
    29.99,
    'EUR',
    'mensuel',
    'particulier',
    -1, -1, -1, -1, -1, 600,
    '["Objets illimités", "Historique illimité", "Support prioritaire"]',
    true,
    false,
    '2024-01-01T00:00:00Z',
    '2024-01-01T00:00:00Z'
),
-- Plans Plateforme
(
    'plan-plateforme-gratuit',
    'Gratuit',
    'Démarrez gratuitement avec 5 utilisateurs et 3 objets par utilisateur.',
    0.00,
    'EUR',
    'mensuel',
    'plateforme',
    3, 2, 3, 30, 50, 60,
    '["1 plateforme", "3 objets par plateforme", "Webhooks"]',
    true,
    false,
    '2024-01-01T00:00:00Z',
    '2024-01-01T00:00:00Z'
),
(
    'plan-plateforme-business',
    'Business',
    'Pour les équipes en croissance avec 50 utilisateurs.',
    49.99,
    'EUR',
    'mensuel',
    'plateforme',
    20, 10, 20, 365, 1000, 300,
    '["3 plateformes", "20 objets par plateforme", "Clés API plateforme"]',
    true,
    true,
    '2024-01-01T00:00:00Z',
    '2024-01-01T00:00:00Z'
),
(
    'plan-plateforme-enterprise',
    'Enterprise',
    'Capacités illimitées et support dédié.',
    199.99,
    'EUR',
    'mensuel',
    'plateforme',
    -1, -1, -1, -1, -1, 2000,
    '["Plateformes illimitées", "SLA garanti", "Support prioritaire dédié"]',
    true,
    false,
    '2024-01-01T00:00:00Z',
    '2024-01-01T00:00:00Z'
);
