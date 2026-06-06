package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.WebhookDelivery;
import com.yowyob.geofence.domain.port.out.WebhookDeliveryPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.WebhookDeliveryPersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Persistence adapter for webhook delivery audit rows.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class WebhookDeliveryPersistenceAdapter implements WebhookDeliveryPersistencePort {

    private final WebhookDeliveryJpaRepository webhook_delivery_jpa_repository;
    private final WebhookDeliveryPersistenceMapper webhook_delivery_persistence_mapper;

    public WebhookDeliveryPersistenceAdapter(
            WebhookDeliveryJpaRepository webhook_delivery_jpa_repository,
            WebhookDeliveryPersistenceMapper webhook_delivery_persistence_mapper
    ) {
        this.webhook_delivery_jpa_repository = webhook_delivery_jpa_repository;
        this.webhook_delivery_persistence_mapper = webhook_delivery_persistence_mapper;
    }

    @Override
    public WebhookDelivery save(WebhookDelivery delivery) {
        return webhook_delivery_persistence_mapper.toDomain(
                webhook_delivery_jpa_repository.save(webhook_delivery_persistence_mapper.toEntity(delivery))
        );
    }

    @Override
    public List<WebhookDelivery> findAllByPlatformIdOrderByDeliveredAtDesc(UUID platform_id) {
        return webhook_delivery_jpa_repository.findAllByPlatformIdOrderByDeliveredAtDesc(platform_id).stream()
                .map(webhook_delivery_persistence_mapper::toDomain)
                .toList();
    }
}
