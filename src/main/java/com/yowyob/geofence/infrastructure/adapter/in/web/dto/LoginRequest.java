package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Request body used for login.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
) {
}
