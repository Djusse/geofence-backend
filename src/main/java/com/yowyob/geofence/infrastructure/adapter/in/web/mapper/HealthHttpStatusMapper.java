package com.yowyob.geofence.infrastructure.adapter.in.web.mapper;

import com.yowyob.geofence.domain.model.HealthState;
import org.springframework.http.HttpStatus;

/**
 * Maps domain health states to HTTP response statuses.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
public final class HealthHttpStatusMapper {

    private HealthHttpStatusMapper() {
    }

    /**
     * Converts a health state to the corresponding HTTP status code.
     *
     * @param health_state domain health state
     * @return HTTP status (200 for UP/DEGRADED, 503 otherwise)
     */
    public static HttpStatus toHttpStatus(HealthState health_state) {
        if (health_state.isSuccessfulResponse()) {
            return HttpStatus.OK;
        }
        return HttpStatus.SERVICE_UNAVAILABLE;
    }
}
