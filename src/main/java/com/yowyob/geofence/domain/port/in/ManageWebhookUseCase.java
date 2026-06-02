package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.WebhookPingResult;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case port for managing webhooks associated with platforms.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface ManageWebhookUseCase {
    Platform configureWebhook(UUID platform_id, String url, String secret);
    Platform toggleWebhook(UUID platform_id, boolean active);
    Platform regenerateWebhookSecret(UUID platform_id);
    Mono<WebhookPingResult> pingWebhook(UUID platform_id);
}
