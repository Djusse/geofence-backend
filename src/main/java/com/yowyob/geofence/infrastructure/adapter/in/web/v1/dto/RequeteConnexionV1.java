package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Login request body for {@code POST /v1/auth/login}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record RequeteConnexionV1(
        @NotBlank @Email String email,
        @NotBlank String motDePasse,
        Boolean seRappelerDeMoi  // Nullable to match frontend optional field
) {
    // Helper method with different name to avoid conflict with record accessor
    public boolean doitSeRappeler() {
        return seRappelerDeMoi != null && seRappelerDeMoi;
    }
}
