package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Device attached to a monitored object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record AppareilV1(
        UUID id,
        UUID objetId,
        String nom,
        String typeAppareil,
        String cleApi,
        String statut,
        Instant createdAt,
        Instant updatedAt
) {
}
