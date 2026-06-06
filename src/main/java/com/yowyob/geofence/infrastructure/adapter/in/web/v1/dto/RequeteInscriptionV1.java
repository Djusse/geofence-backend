package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Registration request for {@code POST /v1/auth/register}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record RequeteInscriptionV1(
        @NotBlank String prenom,
        @NotBlank String nom,
        @NotBlank @Email String email,
        @NotBlank String motDePasse,
        @NotBlank String confirmationMotDePasse,
        @NotNull Boolean acceptationCGU,
        String planId,
        String nomPlateforme,
        String secteurActivite,
        String prenomAdmin,
        String nomAdmin
) {
    public boolean isPlateforme() {
        return nomPlateforme != null && !nomPlateforme.isBlank();
    }
}
