package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Active user subscription for {@code GET /v1/abonnement}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record AbonnementV1(
        UUID id,
        UUID utilisateurId,
        String planId,
        String statut,
        Instant debutPeriodeActuelle,
        Instant finPeriodeActuelle,
        LimitesPlanV1 limites,
        UtilisationAbonnementV1 utilisation,
        PlanAbonnementV1 plan,
        Instant createdAt,
        Instant updatedAt
) {
}
