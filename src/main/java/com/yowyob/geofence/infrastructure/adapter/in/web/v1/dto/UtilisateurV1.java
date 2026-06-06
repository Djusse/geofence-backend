package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Authenticated user profile for {@code /v1}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record UtilisateurV1(
        UUID id,
        String email,
        String prenom,
        String nom,
        String role,
        UUID plateformeId,
        PreferencesUtilisateurV1 preferences,
        Instant createdAt,
        Instant updatedAt,
        Instant dernierConnexionAt
) {
}
