package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.HealthState;
import com.yowyob.geofence.domain.model.HealthStatus;
import com.yowyob.geofence.domain.port.in.CheckHealthUseCase;
import com.yowyob.geofence.domain.port.out.HealthIndicatorPort;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application service implementing the health check use case.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
@Service
public class HealthService implements CheckHealthUseCase {

    private final List<HealthIndicatorPort> health_indicators;

    /**
     * Creates the service with all registered health indicators.
     *
     * @param health_indicators secondary ports reporting component health
     */
    public HealthService(List<HealthIndicatorPort> health_indicators) {
        this.health_indicators = health_indicators;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HealthStatus checkHealth() {
        HealthState[] component_states = health_indicators.stream()
                .map(HealthIndicatorPort::getState)
                .toArray(HealthState[]::new);

        HealthState aggregated_state = HealthState.aggregate(component_states);
        return HealthStatus.of(aggregated_state);
    }
}
