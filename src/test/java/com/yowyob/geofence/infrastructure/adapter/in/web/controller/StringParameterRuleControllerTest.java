package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.DuplicatePossibleValueException;
import com.yowyob.geofence.domain.exception.ParameterTypeMismatchException;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.port.in.ManageStringParameterRulesUseCase;
import com.yowyob.geofence.domain.port.in.ManageStringParameterRulesUseCase.PossibleValueInput;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@WebFluxTest(StringParameterRuleController.class)
@Import(GlobalExceptionHandler.class)
class StringParameterRuleControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManageStringParameterRulesUseCase useCase;

    private final UUID platformId = UUID.randomUUID();
    private final UUID objectId = UUID.randomUUID();
    private final UUID parameterId = UUID.randomUUID();

    private String base() {
        return "/api/platforms/" + platformId + "/objects/" + objectId
                + "/parameters/" + parameterId + "/possible-values";
    }

    @Test
    void shouldAddPossibleValue() {
        PossibleValue value = PossibleValue.create(parameterId, "Marche", true);
        when(useCase.addPossibleValue(eq(platformId), eq(objectId), eq(parameterId), eq("Marche"), anyBoolean()))
                .thenReturn(value);

        webTestClient.post().uri(base())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"value\":\"Marche\",\"triggers_alert\":true}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.value").isEqualTo("Marche")
                .jsonPath("$.triggers_alert").isEqualTo(true);
    }

    @Test
    void shouldReturnBadRequestWhenValueBlank() {
        webTestClient.post().uri(base())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"value\":\"\"}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturnConflictOnDuplicate() {
        when(useCase.addPossibleValue(any(), any(), any(), any(), anyBoolean()))
                .thenThrow(new DuplicatePossibleValueException("dup"));

        webTestClient.post().uri(base())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"value\":\"Marche\"}")
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("POSSIBLE_VALUE_ALREADY_EXISTS");
    }

    @Test
    void shouldReturnBadRequestOnTypeMismatch() {
        when(useCase.listPossibleValues(any(), any(), any()))
                .thenThrow(new ParameterTypeMismatchException("nope"));

        webTestClient.get().uri(base())
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("PARAMETER_TYPE_MISMATCH");
    }

    @Test
    void shouldReplaceValues() {
        when(useCase.replacePossibleValues(eq(platformId), eq(objectId), eq(parameterId), any()))
                .thenReturn(List.of(
                        PossibleValue.create(parameterId, "Marche", false),
                        PossibleValue.create(parameterId, "Arret", true)
                ));

        webTestClient.put().uri(base())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"values\":[{\"value\":\"Marche\"},{\"value\":\"Arret\",\"triggers_alert\":true}]}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2);
    }

    @Test
    void shouldReturnBadRequestWhenReplacementEmpty() {
        webTestClient.put().uri(base())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"values\":[]}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldDeleteValue() {
        UUID valueId = UUID.randomUUID();
        webTestClient.delete().uri(base() + "/" + valueId)
                .exchange()
                .expectStatus().isNoContent();
    }
}
