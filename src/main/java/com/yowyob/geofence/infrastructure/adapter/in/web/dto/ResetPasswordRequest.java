package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body used for password reset.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record ResetPasswordRequest(
        @NotBlank String username,
        @NotBlank String new_password
) {
}
