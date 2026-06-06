package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.WebhookDelivery;

import java.util.List;
import java.util.UUID;

/**
 * Persists webhook delivery attempts for platform audit trails.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface WebhookDeliveryPersistencePort {

    WebhookDelivery save(WebhookDelivery delivery);

    List<WebhookDelivery> findAllByPlatformIdOrderByDeliveredAtDesc(UUID platform_id);
}
