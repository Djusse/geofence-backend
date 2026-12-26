package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Alert representation for {@code /v1/alertes}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record AlerteV1(
        UUID id,
        UUID objetId,
        UUID parametreId,
        String parametreNom,
        String typeParametre,
        UUID plateformeId,
        String severite,
        String message,
        String valeurDeclenchement,
        boolean estLue,
        Instant declencheeAt,
        Instant lueAt
) {

    public AlerteV1 withMessage(String translated) {
        return new AlerteV1(id, objetId, parametreId, parametreNom, typeParametre, plateformeId, severite, translated, valeurDeclenchement, estLue, declencheeAt, lueAt);
    }
}
