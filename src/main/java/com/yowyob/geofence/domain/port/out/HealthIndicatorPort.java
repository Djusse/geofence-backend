package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.HealthState;

/**
 * Secondary port for reporting the health of an application component.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
public interface HealthIndicatorPort {

    /**
     * Returns the name of the monitored component.
     *
     * @return component name
     */
    String componentName();

    /**
     * Returns the current health state of the component.
     *
     * @return current {@link HealthState}
     */
    HealthState getState();
}
