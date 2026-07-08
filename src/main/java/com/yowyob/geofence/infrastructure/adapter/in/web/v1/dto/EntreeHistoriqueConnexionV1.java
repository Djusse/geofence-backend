package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Login session history entry for {@code GET /v1/profil/sessions}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record EntreeHistoriqueConnexionV1(
        UUID id,
        UUID utilisateurId,
        String appareil,
        String adresseIp,
        String localisationApproximative,
        Instant connectedAt,
        boolean estSessionActive
) {
}
