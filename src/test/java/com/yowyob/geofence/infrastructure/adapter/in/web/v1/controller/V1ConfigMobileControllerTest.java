package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.domain.exception.MobileConfigTokenExpiredException;
import com.yowyob.geofence.domain.exception.MobileConfigTokenNotFoundException;
import com.yowyob.geofence.domain.exception.MobileConfigUnavailableException;
import com.yowyob.geofence.domain.port.in.ManageMobileConfigTokenUseCase;
import com.yowyob.geofence.domain.port.in.MobileConfigPayload;
import com.yowyob.geofence.infrastructure.adapter.in.web.controller.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Web layer tests of the public L8.2 resolution endpoint.
 *
 * <p>The route is anonymous by design: the pairing token is the capability. What
 * this suite pins down is the payload shape the mobile app consumes and the HTTP
 * semantics that tell it whether to retry or to ask for a fresh QR code.</p>
 */
@WebFluxTest(V1ConfigMobileController.class)
@Import(GlobalExceptionHandler.class)
class V1ConfigMobileControllerTest {

    private static final String RAW_TOKEN = "abcDEF123_-xyz";

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManageMobileConfigTokenUseCase manage_mobile_config_token_use_case;

    @Test
    void shouldResolveThePayloadAndForbidCaching() {
        UUID object_id = UUID.randomUUID();
        UUID device_id = UUID.randomUUID();
        Instant expires_at = Instant.parse("2026-12-28T10:00:00Z");

        when(manage_mobile_config_token_use_case.resolvePayload(eq(RAW_TOKEN)))
                .thenReturn(new MobileConfigPayload(
                        object_id, device_id, "mobile_app", "Camion 1",
                        configuration(), expires_at, Instant.parse("2026-11-28T10:00:00Z")
                ));

        webTestClient.get()
                .uri("/v1/config-mobile/{token}", RAW_TOKEN)
                .exchange()
                .expectStatus().isOk()
                // The payload embeds an API key and revocation must bite at once.
                .expectHeader().valueMatches("Cache-Control", "(?i).*no-store.*")
                .expectHeader().valueEquals("Pragma", "no-cache")
                .expectHeader().valueEquals("X-Content-Type-Options", "nosniff")
                .expectBody()
                .jsonPath("$.objetId").isEqualTo(object_id.toString())
                .jsonPath("$.appareilId").isEqualTo(device_id.toString())
                .jsonPath("$.typeAppareil").isEqualTo("mobile_app")
                .jsonPath("$.nomObjet").isEqualTo("Camion 1")
                .jsonPath("$.configuration.schema").isEqualTo("geofence-mobile-config")
                // The interval is the whole reason this endpoint exists (L6 + L8).
                .jsonPath("$.configuration.transmissionIntervalSeconds").isEqualTo(120);
    }

    @Test
    void shouldMapAnUnknownTokenTo404() {
        when(manage_mobile_config_token_use_case.resolvePayload(eq("unknown")))
                .thenThrow(new MobileConfigTokenNotFoundException("Lien de configuration introuvable."));

        webTestClient.get()
                .uri("/v1/config-mobile/{token}", "unknown")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.code").isEqualTo("MOBILE_CONFIG_TOKEN_NOT_FOUND");
    }

    @Test
    void shouldMapAnExpiredTokenTo410() {
        when(manage_mobile_config_token_use_case.resolvePayload(eq("stale")))
                .thenThrow(new MobileConfigTokenExpiredException("Ce lien de configuration a expiré."));

        webTestClient.get()
                .uri("/v1/config-mobile/{token}", "stale")
                .exchange()
                .expectStatus().isEqualTo(410)
                .expectBody()
                .jsonPath("$.code").isEqualTo("MOBILE_CONFIG_TOKEN_EXPIRED");
    }

    @Test
    void shouldMapAnUnpairableDeviceTo409() {
        when(manage_mobile_config_token_use_case.resolvePayload(eq("hardware")))
                .thenThrow(new MobileConfigUnavailableException("Le dispositif est désactivé."));

        webTestClient.get()
                .uri("/v1/config-mobile/{token}", "hardware")
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.code").isEqualTo("MOBILE_CONFIG_UNAVAILABLE");
    }

    private static Map<String, Object> configuration() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("v", 1);
        payload.put("schema", "geofence-mobile-config");
        payload.put("lienEnvoi", "https://api.test/v1/mesures/" + UUID.randomUUID() + "?apiKey=dev_x");
        payload.put("transmissionIntervalSeconds", 120);
        payload.put("capteursCatalogue", List.of());
        payload.put("capteursFictifs", List.of());
        return payload;
    }
}
