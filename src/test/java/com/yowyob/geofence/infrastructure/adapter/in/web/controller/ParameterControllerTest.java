package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@WebFluxTest(ParameterController.class)
@Import(GlobalExceptionHandler.class)
class ParameterControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManageParameterUseCase manageParameterUseCase;

    @Test
    void shouldCreateNumericParameter() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        NumericParameter parameter = NumericParameter.create(object_id, "temp", "{\"value\":1}", BigDecimal.ONE);

        when(manageParameterUseCase.createNumericParameter(
                eq(platform_id), eq(object_id), eq("temp"), eq("{\"value\":1}"), eq(BigDecimal.ONE)
        )).thenReturn(parameter);

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects/{objectId}/parameters/numeric",
                        platform_id, object_id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"temp\",\"last_value\":\"{\\\"value\\\":1}\",\"storage_precision\":1}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.parameter_type").isEqualTo("NUMERIC");
    }

    @Test
    void shouldListParametersFilteredByType() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        StringParameter parameter = StringParameter.create(object_id, "status", "{\"value\":\"OK\"}");
        when(manageParameterUseCase.listParameters(platform_id, object_id, ParameterType.STRING))
                .thenReturn(List.of(parameter));

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/platforms/{platformId}/objects/{objectId}/parameters")
                        .queryParam("type", "STRING")
                        .build(platform_id, object_id))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].parameter_type").isEqualTo("STRING");
    }

    @Test
    void shouldListAllParametersWhenTypeOmitted() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        when(manageParameterUseCase.listParameters(platform_id, object_id, null))
                .thenReturn(List.of());

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects/{objectId}/parameters", platform_id, object_id)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void shouldReturnNotFoundWhenParameterMissing() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        UUID parameter_id = UUID.randomUUID();
        when(manageParameterUseCase.getParameter(platform_id, object_id, parameter_id))
                .thenReturn(Optional.empty());

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}",
                        platform_id, object_id, parameter_id)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void shouldUpdateParameterValue() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        UUID parameter_id = UUID.randomUUID();
        NumericParameter parameter = NumericParameter.create(object_id, "temp", "{\"value\":2}", BigDecimal.ONE);
        when(manageParameterUseCase.updateParameterValue(
                eq(platform_id), eq(object_id), eq(parameter_id), eq("{\"value\":2}")
        )).thenReturn(parameter);

        webTestClient.put()
                .uri("/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}/value",
                        platform_id, object_id, parameter_id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"last_value\":\"{\\\"value\\\":2}\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.last_value").isEqualTo("{\"value\":2}");
    }
}
