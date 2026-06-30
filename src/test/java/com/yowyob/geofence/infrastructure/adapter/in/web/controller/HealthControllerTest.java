package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.HealthState;
import com.yowyob.geofence.domain.model.HealthStatus;
import com.yowyob.geofence.domain.port.in.CheckHealthUseCase;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.mockito.Mockito.when;

/**
 * Web layer tests for {@link HealthController}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
@WebFluxTest(HealthController.class)
class HealthControllerTest {

    @Autowired
    private WebTestClient web_test_client;

    @MockitoBean
    private CheckHealthUseCase check_health_use_case;

    @ParameterizedTest
    @EnumSource(HealthState.class)
    void shouldReturnHealthStateWithMatchingHttpStatus(HealthState health_state) {
        when(check_health_use_case.checkHealth()).thenReturn(HealthStatus.of(health_state));

        HttpStatus expected_status = health_state.isSuccessfulResponse()
                ? HttpStatus.OK
                : HttpStatus.SERVICE_UNAVAILABLE;

        web_test_client.get()
                .uri("/api/health")
                .exchange()
                .expectStatus().isEqualTo(expected_status)
                .expectBody()
                .jsonPath("$.status").isEqualTo(health_state.name());
    }
}
