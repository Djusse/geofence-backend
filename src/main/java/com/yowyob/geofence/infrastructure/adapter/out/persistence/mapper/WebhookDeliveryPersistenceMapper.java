package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.WebhookDelivery;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.WebhookDeliveryEntity;
import org.springframework.stereotype.Component;

/**
 * Maps webhook delivery domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class WebhookDeliveryPersistenceMapper {

    public WebhookDelivery toDomain(WebhookDeliveryEntity entity) {
        if (entity == null) {
            return null;
        }
        return new WebhookDelivery(
                entity.getId(),
                entity.getPlatformId(),
                entity.getAlertId(),
                entity.getStatut(),
                entity.getHttpCode(),
                entity.getAttempt(),
                entity.getMaxAttempts(),
                entity.getDeliveredAt(),
                entity.getErrorMessage(),
                entity.getPayloadType()
        );
    }

    public WebhookDeliveryEntity toEntity(WebhookDelivery domain) {
        if (domain == null) {
            return null;
        }
        return new WebhookDeliveryEntity(
                domain.id(),
                domain.platformId(),
                domain.alertId(),
                domain.statut(),
                domain.httpCode(),
                domain.attempt(),
                domain.maxAttempts(),
                domain.deliveredAt(),
                domain.errorMessage(),
                domain.payloadType()
        );
    }
}
