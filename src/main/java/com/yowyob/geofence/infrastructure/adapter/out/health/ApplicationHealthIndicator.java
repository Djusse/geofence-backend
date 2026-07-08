package com.yowyob.geofence.infrastructure.adapter.out.health;

import com.yowyob.geofence.domain.model.HealthState;
import com.yowyob.geofence.domain.port.out.HealthIndicatorPort;
import org.springframework.stereotype.Component;

/**
 * Health indicator for the core application runtime.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
@Component
public class ApplicationHealthIndicator implements HealthIndicatorPort {

    private static final String COMPONENT_NAME = "application";

    /**
     * {@inheritDoc}
     */
    @Override
    public String componentName() {
        return COMPONENT_NAME;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HealthState getState() {
        return HealthState.UP;
    }
}
