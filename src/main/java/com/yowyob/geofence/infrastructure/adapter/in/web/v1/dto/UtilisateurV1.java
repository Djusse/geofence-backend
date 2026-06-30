package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Authenticated user profile for {@code /v1}.
 *
 * <p>The {@code kernel*} fields are optionally populated from the Kernel API
 * ({@code GET /api/actors/me}) and may be {@code null} if the Kernel is
 * unreachable or has not yet indexed the actor.</p>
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
        Instant dernierConnexionAt,
        // ── Kernel enrichment (nullable) ──────────────────────────────────────
        Boolean kernelVerifie,
        Boolean kernelActif,
        Boolean kernelDisponible,
        String kernelNiu,
        String kernelNumeroRegistreCommerce,
        String kernelSiteWeb,
        String kernelTelephone,
        String kernelAdressePrivee,
        String kernelAdresseCommerciale,
        String kernelBiographie
) {
}

