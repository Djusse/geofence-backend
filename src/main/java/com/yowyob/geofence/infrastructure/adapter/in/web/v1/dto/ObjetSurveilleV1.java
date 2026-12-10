package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Monitored object representation for {@code /v1/objets}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ObjetSurveilleV1(
        UUID id,
        String nom,
        String description,
        String type,
        UUID utilisateurId,
        /** Identifiant de l'utilisateur final chez le partenaire (P5), null si non fourni. */
        String identifiantUtilisateur,
        UUID plateformeId,
        String statut,
        Instant createdAt,
        Instant updatedAt,
        Instant derniereMesureAt,
        List<ParametreV1> parametres,
        List<AppareilV1> appareils,
        List<PhotoObjetV1> photos
) {
}
