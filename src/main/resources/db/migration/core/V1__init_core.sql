-- Activation de l'extension UUID et PostGIS sur la BD si nécessaire
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "postgis";

-- Création de la table des abonnements (subscriptions)
CREATE TABLE IF NOT EXISTS subscriptions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(50) NOT NULL UNIQUE,
    price DECIMAL(10, 2) NOT NULL,
    max_objects INT, -- NULL signifie illimité
    max_parameters_per_object INT, -- NULL signifie illimité
    plan_type VARCHAR(20) NOT NULL, -- 'INDIVIDUAL' ou 'PLATFORM'
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Création de la table des comptes génériques (accounts)
CREATE TABLE IF NOT EXISTS accounts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL, -- 'SUPERADMIN', 'PLATFORM_ADMIN', 'INDIVIDUAL'
    active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Table spécifique aux Plateformes
CREATE TABLE IF NOT EXISTS platforms (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    account_id UUID NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    webhook_url VARCHAR(255),
    subscription_id UUID NOT NULL REFERENCES subscriptions(id),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Table des clés d'API système des Plateformes
CREATE TABLE IF NOT EXISTS platform_api_keys (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    platform_id UUID NOT NULL REFERENCES platforms(id) ON DELETE CASCADE,
    api_key VARCHAR(100) NOT NULL UNIQUE, -- préfixé par 'plt_'
    active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at TIMESTAMPTZ
);

-- Table spécifique aux Individus (B2C)
CREATE TABLE IF NOT EXISTS individuals (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    account_id UUID NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
    subscription_id UUID NOT NULL REFERENCES subscriptions(id),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Insérer quelques abonnements par défaut
INSERT INTO subscriptions (name, price, max_objects, max_parameters_per_object, plan_type)
VALUES 
('INDIVIDUAL_FREE', 0.00, 2, 2, 'INDIVIDUAL'),
('INDIVIDUAL_STANDARD', 4.99, 10, 5, 'INDIVIDUAL'),
('INDIVIDUAL_PREMIUM', 14.99, NULL, NULL, 'INDIVIDUAL'),
('PLATFORM_FREE', 0.00, 5, 2, 'PLATFORM'), -- 5 users, 3 objects per user, 2 parameters per object (simulé)
('PLATFORM_BUSINESS', 99.00, 50, 10, 'PLATFORM'),
('PLATFORM_ENTERPRISE', 499.00, NULL, NULL, 'PLATFORM')
ON CONFLICT (name) DO NOTHING;
