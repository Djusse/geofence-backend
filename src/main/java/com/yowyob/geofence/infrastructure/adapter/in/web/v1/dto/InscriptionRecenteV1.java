package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Recent account registration for SuperAdmin dashboards.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record InscriptionRecenteV1(
        UUID id,
        String type,
        String nom,
        String email,
        String plan,
        Instant date,
        String statut
) {
}
