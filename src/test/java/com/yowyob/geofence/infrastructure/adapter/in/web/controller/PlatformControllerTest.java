package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformSummary;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.domain.port.in.CreatePlatformUseCase;
import com.yowyob.geofence.domain.port.in.GetPlatformSummaryUseCase;
import com.yowyob.geofence.domain.port.in.GetPlatformUseCase;
import com.yowyob.geofence.domain.port.in.ManageWebhookUseCase;
import com.yowyob.geofence.domain.port.in.UpdatePlatformUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Web slice tests for {@link PlatformController}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@WebFluxTest(PlatformController.class)
@Import(GlobalExceptionHandler.class)
class PlatformControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private CreatePlatformUseCase createPlatformUseCase;

    @MockitoBean
    private UpdatePlatformUseCase updatePlatformUseCase;

    @MockitoBean
    private GetPlatformUseCase getPlatformUseCase;

    @MockitoBean
    private ManageWebhookUseCase manageWebhookUseCase;

    @MockitoBean
    private GetPlatformSummaryUseCase getPlatformSummaryUseCase;

    @Test
    void shouldCreatePlatformSuccessfully() {
        UUID developerId = UUID.randomUUID();
        Platform platform = new Platform(
                UUID.randomUUID(), developerId, "My Platform", "desc", true,
                Instant.now(), Instant.now(), null
        );

        when(createPlatformUseCase.createPlatform(eq(developerId), eq("My Platform"), eq("desc")))
                .thenReturn(platform);

        String body = """
                {
                    "developer_id": "%s",
                    "name": "My Platform",
                    "description": "desc"
                }
                """.formatted(developerId);

        webTestClient.post()
                .uri("/api/platforms")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("My Platform")
                .jsonPath("$.description").isEqualTo("desc")
                .jsonPath("$.active").isEqualTo(true);
    }

    @Test
    void shouldConfigureWebhookSuccessfully() {
        UUID platformId = UUID.randomUUID();
        Webhook webhook = new Webhook("https://example.com/webhook", "mysecret", true, Instant.now());
        Platform platform = new Platform(
                platformId, UUID.randomUUID(), "My Platform", "desc", true,
                Instant.now(), Instant.now(), webhook
        );

        when(manageWebhookUseCase.configureWebhook(eq(platformId), eq("https://example.com/webhook"), eq("mysecret")))
                .thenReturn(platform);

        String body = """
                {
                    "url": "https://example.com/webhook",
                    "secret": "mysecret"
                }
                """;

        webTestClient.post()
                .uri("/api/platforms/{id}/webhook", platformId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.webhook.url").isEqualTo("https://example.com/webhook")
                .jsonPath("$.webhook.secret").isEqualTo("mysecret")
                .jsonPath("$.webhook.active").isEqualTo(true);
    }

    @Test
    void shouldGetPlatformSummarySuccessfully() {
        UUID developerId = UUID.randomUUID();
        PlatformSummary summary = new PlatformSummary(5, 4, 1, 10, 5);

        when(getPlatformSummaryUseCase.getPlatformSummary(developerId)).thenReturn(summary);

        webTestClient.get()
                .uri("/api/developers/{developerId}/platforms/summary", developerId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.total_platforms").isEqualTo(5)
                .jsonPath("$.active_platforms").isEqualTo(4)
                .jsonPath("$.inactive_platforms").isEqualTo(1)
                .jsonPath("$.max_platforms_allowed").isEqualTo(10)
                .jsonPath("$.remaining_slots").isEqualTo(5);
    }
}
