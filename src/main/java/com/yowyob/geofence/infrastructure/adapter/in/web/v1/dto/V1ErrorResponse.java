package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;
import java.util.Map;

/**
 * Standard error body for {@code /v1} endpoints (French camelCase contract).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record V1ErrorResponse(
        String message,
        String code,
        int statut,
        Map<String, List<String>> details
) {
}
