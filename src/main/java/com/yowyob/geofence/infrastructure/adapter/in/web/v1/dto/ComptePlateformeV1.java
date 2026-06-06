package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * SuperAdmin view of a developer platform account.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ComptePlateformeV1(
        UUID id,
        String nom,
        String emailContact,
        String planNom,
        boolean estActive,
        boolean estSuspendue,
        String raisonSuspension,
        long nombreUtilisateurs,
        long nombreObjets,
        Instant createdAt
) {
}
