package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Webhook delivery history entry for platform admin.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record LivraisonWebhookV1(
        UUID id,
        UUID plateformeId,
        String statut,
        Integer codeHttp,
        int tentative,
        int maxTentatives,
        Instant deliveredAt,
        String messageErreur,
        String payloadType
) {
}
