package com.yowyob.geofence.infrastructure.adapter.in.web.v1.security;

import com.yowyob.geofence.domain.model.UserRole;

import java.util.UUID;

/**
 * Authenticated principal attached to {@code /v1} requests after JWT validation.
 *
 * <p>The {@code raw_jwt_token} field carries the original Bearer token so it can be
 * forwarded transparently to the Kernel API for actor enrichment calls without
 * needing to re-parse the {@code Authorization} header further down the stack.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record V1Authentication(
        UUID user_id,
        UserRole role,
        UUID platform_id,
        /** The raw JWT Bearer token extracted from the incoming request. May be {@code null} for API-key-authenticated requests. */
        String raw_jwt_token
) {
}
