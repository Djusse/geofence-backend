package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.HealthState;
import com.yowyob.geofence.domain.model.HealthStatus;
import com.yowyob.geofence.domain.port.out.HealthIndicatorPort;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link HealthService}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
class HealthServiceTest {

    @Test
    void shouldReturnUnknownWhenNoHealthIndicatorIsRegistered() {
        HealthService health_service = new HealthService(List.of());

        HealthStatus health_status = health_service.checkHealth();

        assertThat(health_status.state()).isEqualTo(HealthState.UNKNOWN);
    }

    @Test
    void shouldAggregateHealthStatesFromAllIndicators() {
        HealthIndicatorPort up_indicator = mock(HealthIndicatorPort.class);
        HealthIndicatorPort degraded_indicator = mock(HealthIndicatorPort.class);
        when(up_indicator.getState()).thenReturn(HealthState.UP);
        when(degraded_indicator.getState()).thenReturn(HealthState.DEGRADED);

        HealthService health_service = new HealthService(List.of(up_indicator, degraded_indicator));

        HealthStatus health_status = health_service.checkHealth();

        assertThat(health_status.state()).isEqualTo(HealthState.DEGRADED);
    }
}
