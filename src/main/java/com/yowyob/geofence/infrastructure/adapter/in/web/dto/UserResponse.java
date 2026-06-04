package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.yowyob.geofence.domain.model.UserRole;

import java.time.Instant;
import java.util.UUID;

/**
 * Response body for user data exposure.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record UserResponse(
        UUID id,
        String first_name,
        String last_name,
        String email,
        String username,
        UserRole role,
        boolean active,
        boolean suspended,
        Instant created_at,
        Instant updated_at
) {
}
