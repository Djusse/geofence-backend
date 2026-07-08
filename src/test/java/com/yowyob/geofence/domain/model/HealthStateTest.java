package com.yowyob.geofence.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link HealthState}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
class HealthStateTest {

    @Test
    void shouldReturnUnknownWhenNoComponentStateIsProvided() {
        HealthState aggregated_state = HealthState.aggregate();

        assertThat(aggregated_state).isEqualTo(HealthState.UNKNOWN);
    }

    @Test
    void shouldReturnUpWhenAllComponentsAreUp() {
        HealthState aggregated_state = HealthState.aggregate(
                HealthState.UP,
                HealthState.UP
        );

        assertThat(aggregated_state).isEqualTo(HealthState.UP);
    }

    @Test
    void shouldReturnDownWhenAtLeastOneComponentIsDown() {
        HealthState aggregated_state = HealthState.aggregate(
                HealthState.UP,
                HealthState.DEGRADED,
                HealthState.DOWN
        );

        assertThat(aggregated_state).isEqualTo(HealthState.DOWN);
    }

    @Test
    void shouldReturnOutOfServiceWhenNoComponentIsDown() {
        HealthState aggregated_state = HealthState.aggregate(
                HealthState.UP,
                HealthState.OUT_OF_SERVICE
        );

        assertThat(aggregated_state).isEqualTo(HealthState.OUT_OF_SERVICE);
    }

    @Test
    void shouldReturnDegradedWhenItIsTheMostSevereState() {
        HealthState aggregated_state = HealthState.aggregate(
                HealthState.UP,
                HealthState.DEGRADED
        );

        assertThat(aggregated_state).isEqualTo(HealthState.DEGRADED);
    }

    @ParameterizedTest
    @EnumSource(value = HealthState.class, names = {"UP", "DEGRADED"})
    void shouldTreatStateAsSuccessfulResponse(HealthState health_state) {
        assertThat(health_state.isSuccessfulResponse()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = HealthState.class, names = {"DOWN", "OUT_OF_SERVICE", "UNKNOWN"})
    void shouldTreatStateAsUnsuccessfulResponse(HealthState health_state) {
        assertThat(health_state.isSuccessfulResponse()).isFalse();
    }
}
