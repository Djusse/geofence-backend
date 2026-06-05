package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertSummary;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@WebFluxTest(AlertController.class)
@Import(GlobalExceptionHandler.class)
class AlertControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManageAlertsUseCase useCase;

    private Alert sampleAlert() {
        ObjectParameter param = new NumericParameter(UUID.randomUUID(), UUID.randomUUID(), "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        return Alert.raise(UUID.randomUUID(), UUID.randomUUID(), param, UUID.randomUUID(), UUID.randomUUID(), UserRole.DEVELOPER,
                new RuleViolation(RuleType.SIMPLE_THRESHOLD, Severity.WARNING, "25", "above max"));
    }

    @Test
    void listsAlerts() {
        when(useCase.list(any(AlertFilter.class), anyInt(), anyInt())).thenReturn(List.of(sampleAlert()));
        webTestClient.get().uri("/api/alerts")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].ruleType").isEqualTo("SIMPLE_THRESHOLD");
    }

    @Test
    void getReturnsNotFoundWhenMissing() {
        UUID id = UUID.randomUUID();
        when(useCase.get(id)).thenReturn(Optional.empty());
        webTestClient.get().uri("/api/alerts/" + id)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("ALERT_NOT_FOUND");
    }

    @Test
    void marksAlertRead() {
        Alert a = sampleAlert();
        a.markRead();
        when(useCase.markRead(any())).thenReturn(a);
        webTestClient.post().uri("/api/alerts/" + a.id() + "/read")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("READ");
    }

    @Test
    void returnsSummary() {
        when(useCase.summary(any())).thenReturn(new AlertSummary(10, 4, 6));
        webTestClient.get().uri("/api/alerts/summary")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.total").isEqualTo(10)
                .jsonPath("$.unread").isEqualTo(4);
    }

    @Test
    void marksAllRead() {
        when(useCase.markAllRead(any())).thenReturn(5L);
        webTestClient.post().uri("/api/alerts/read-all")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.updated").isEqualTo(5);
    }

    @Test
    void deletesAlert() {
        UUID id = UUID.randomUUID();
        webTestClient.delete().uri("/api/alerts/" + id)
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void listsByDeveloperScope() {
        when(useCase.list(any(AlertFilter.class), anyInt(), anyInt())).thenReturn(List.of(sampleAlert()));
        webTestClient.get().uri("/api/developers/" + UUID.randomUUID() + "/alerts")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1);
    }
}
