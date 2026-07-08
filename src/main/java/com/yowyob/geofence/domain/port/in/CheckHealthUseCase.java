package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.HealthStatus;

/**
 * Primary port for checking application health.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
public interface CheckHealthUseCase {

    /**
     * Returns the current health status of the application.
     *
     * @return current {@link HealthStatus}
     */
    HealthStatus checkHealth();
}
