package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * SuperAdmin view of an individual user account.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record CompteParticulierV1(
        UUID id,
        String prenom,
        String nom,
        String email,
        String planNom,
        boolean estActive,
        boolean estSuspendue,
        String raisonSuspension,
        long nombreObjets,
        Instant createdAt
) {
}
