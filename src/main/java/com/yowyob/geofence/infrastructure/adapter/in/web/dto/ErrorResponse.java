package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import java.time.Instant;

/**
 * Standard API error response.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record ErrorResponse(
        String error_code,
        String message,
        Instant timestamp,
        String path
) {
}
