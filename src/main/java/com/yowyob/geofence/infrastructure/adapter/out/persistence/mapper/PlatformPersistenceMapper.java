package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PlatformEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.WebhookEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for converting between platform domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class PlatformPersistenceMapper {

    public Platform toDomain(PlatformEntity entity) {
        if (entity == null) {
            return null;
        }

        Webhook webhook = toWebhookDomain(entity.getWebhook());

        return new Platform(
                entity.getId(),
                entity.getDeveloperId(),
                entity.getName(),
                entity.getDescription(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                webhook
        );
    }

    public PlatformEntity toEntity(Platform domain) {
        if (domain == null) {
            return null;
        }

        WebhookEntity webhook_entity = toWebhookEntity(domain.webhook());

        return new PlatformEntity(
                domain.id(),
                domain.developer_id(),
                domain.name(),
                domain.description(),
                domain.isActive(),
                domain.created_at(),
                domain.updated_at(),
                webhook_entity
        );
    }

    public Webhook toWebhookDomain(WebhookEntity entity) {
        if (entity == null || entity.getUrl() == null) {
            return null;
        }
        return new Webhook(
                entity.getUrl(),
                entity.getSecret(),
                entity.getActive() != null ? entity.getActive() : false,
                entity.getCreatedAt(),
                entity.getMaxAttempts() != null ? entity.getMaxAttempts() : 3,
                entity.getEmailAlert() != null ? entity.getEmailAlert() : true
        );
    }

    public WebhookEntity toWebhookEntity(Webhook domain) {
        if (domain == null) {
            return null;
        }
        return new WebhookEntity(
                domain.url(),
                domain.secret(),
                domain.isActive(),
                domain.created_at(),
                domain.nombreTentativesMax(),
                domain.alerteEmailApresEchec()
        );
    }
}
