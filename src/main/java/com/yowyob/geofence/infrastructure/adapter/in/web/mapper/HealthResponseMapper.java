package com.yowyob.geofence.infrastructure.adapter.in.web.mapper;

import com.yowyob.geofence.domain.model.HealthStatus;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.HealthResponse;

/**
 * Maps domain health objects to web response DTOs.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
public final class HealthResponseMapper {

    private HealthResponseMapper() {
    }

    /**
     * Converts a domain health status to an HTTP response DTO.
     *
     * @param health_status domain health status
     * @return mapped {@link HealthResponse}
     */
    public static HealthResponse toResponse(HealthStatus health_status) {
        return new HealthResponse(health_status.state().name());
    }
}
