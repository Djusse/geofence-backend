package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Measurement history point for {@code GET /v1/objets/{id}/mesures}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record MesureV1(
        UUID id,
        UUID parametreId,
        UUID objetId,
        UUID appareilId,
        Object valeur,
        Instant timestamp,
        String statut
) {
}
