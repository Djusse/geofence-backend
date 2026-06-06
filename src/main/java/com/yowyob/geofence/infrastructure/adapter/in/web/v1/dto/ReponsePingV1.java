package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * Connectivity check response for {@code GET /v1/mesures/{objetId}/ping}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ReponsePingV1(
        boolean ok
) {
}
