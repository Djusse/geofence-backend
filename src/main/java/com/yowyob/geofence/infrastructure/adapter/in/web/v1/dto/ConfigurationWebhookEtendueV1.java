package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Extended webhook configuration for {@code /v1/plateforme/webhook}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ConfigurationWebhookEtendueV1(
        UUID id,
        UUID plateformeId,
        String url,
        String secret,
        boolean estActive,
        Instant dernierTestAt,
        Boolean dernierTestReussi,
        int nombreTentativesMax,
        boolean alerteEmailApresEchec,
        Instant createdAt,
        Instant updatedAt
) {
}
