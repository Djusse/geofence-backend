package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Platform organization API key.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record CleApiPlateformeV1(
        UUID id,
        UUID plateformeId,
        String nom,
        String clePartielle,
        String cleComplete,
        Instant expireAt,
        boolean estActive,
        Instant createdAt,
        Instant revokedAt
) {
}
