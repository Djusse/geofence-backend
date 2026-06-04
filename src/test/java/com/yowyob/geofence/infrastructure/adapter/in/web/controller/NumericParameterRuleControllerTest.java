package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.RuleTypeConflictException;
import com.yowyob.geofence.domain.model.NumericRuleConfiguration;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TrendRule;
import com.yowyob.geofence.domain.model.TrendType;
import com.yowyob.geofence.domain.port.in.ManageNumericParameterRulesUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@WebFluxTest(NumericParameterRuleController.class)
@Import(GlobalExceptionHandler.class)
class NumericParameterRuleControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManageNumericParameterRulesUseCase useCase;

    private final UUID platformId = UUID.randomUUID();
    private final UUID objectId = UUID.randomUUID();
    private final UUID parameterId = UUID.randomUUID();

    private String base() {
        return "/api/platforms/" + platformId + "/objects/" + objectId
                + "/parameters/" + parameterId + "/numeric-rules";
    }

    @Test
    void shouldSetSimpleThreshold() {
        SimpleThresholdRule rule = SimpleThresholdRule.create(parameterId, new BigDecimal("10"), new BigDecimal("20"), true, true);
        when(useCase.setSimpleThreshold(eq(platformId), eq(objectId), eq(parameterId), any(), any(), anyBoolean(), anyBoolean()))
                .thenReturn(rule);

        webTestClient.put().uri(base() + "/simple")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"min_threshold\":10,\"max_threshold\":20,\"alert_if_below\":true,\"alert_if_above\":true}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.rule_type").isEqualTo("SIMPLE")
                .jsonPath("$.simple_threshold.min_threshold").isEqualTo(10);
    }

    @Test
    void shouldReturnConflictWhenOtherRuleExists() {
        when(useCase.setSimpleThreshold(any(), any(), any(), any(), any(), anyBoolean(), anyBoolean()))
                .thenThrow(new RuleTypeConflictException("conflict"));

        webTestClient.put().uri(base() + "/simple")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"min_threshold\":10,\"max_threshold\":20,\"alert_if_below\":true,\"alert_if_above\":true}")
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("RULE_TYPE_ALREADY_CONFIGURED");
    }

    @Test
    void shouldSetTrend() {
        TrendRule rule = TrendRule.create(parameterId, TrendType.HAUSSE, new BigDecimal("20"), 15);
        when(useCase.setTrend(eq(platformId), eq(objectId), eq(parameterId), eq(TrendType.HAUSSE), any(), anyInt()))
                .thenReturn(rule);

        webTestClient.put().uri(base() + "/trend")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"trend_type\":\"HAUSSE\",\"percentage\":20,\"duration_minutes\":15}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.rule_type").isEqualTo("TREND")
                .jsonPath("$.trend.trend_type").isEqualTo("HAUSSE");
    }

    @Test
    void shouldRejectTrendWithMissingFields() {
        webTestClient.put().uri(base() + "/trend")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"percentage\":20}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldRejectDynamicWithNoSlots() {
        webTestClient.put().uri(base() + "/dynamic")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"time_slots\":[]}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldGetRulesWhenNoneConfigured() {
        when(useCase.getRules(platformId, objectId, parameterId))
                .thenReturn(NumericRuleConfiguration.empty());

        webTestClient.get().uri(base())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.rule_type").isEqualTo("NONE");
    }

    @Test
    void shouldClearRules() {
        webTestClient.delete().uri(base())
                .exchange()
                .expectStatus().isNoContent();
    }
}
