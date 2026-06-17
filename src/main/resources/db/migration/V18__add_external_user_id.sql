-- 1. Ajout de l'identifiant utilisateur externe sur les objets de plateforme
ALTER TABLE platform_objects ADD COLUMN external_user_id VARCHAR(255) NULL;
CREATE INDEX idx_platform_objects_external_user ON platform_objects (platform_id, external_user_id);

-- 2. Ajout de l'identifiant utilisateur externe sur les alertes pour accélération du dispatch de webhook
ALTER TABLE alerts ADD COLUMN external_user_id VARCHAR(255) NULL;
