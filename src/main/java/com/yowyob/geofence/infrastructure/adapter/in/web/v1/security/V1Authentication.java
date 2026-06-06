package com.yowyob.geofence.infrastructure.adapter.in.web.v1.security;

import com.yowyob.geofence.domain.model.UserRole;

import java.util.UUID;

/**
 * Authenticated principal attached to {@code /v1} requests after JWT validation.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record V1Authentication(
        UUID user_id,
        UserRole role,
        UUID platform_id
) {
}
