package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.yowyob.geofence.domain.model.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request body used for user registration.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record RegisterUserRequest(
        @NotBlank String first_name,
        @NotBlank String last_name,
        @NotBlank @Email String email,
        @NotBlank String username,
        @NotBlank String password,
        @NotNull UserRole role
) {
}
