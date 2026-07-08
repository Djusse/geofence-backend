package com.yowyob.geofence.infrastructure.adapter.out.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.KernelSubscription;
import com.yowyob.geofence.domain.port.out.KernelSubscriptionPort;
import com.yowyob.geofence.infrastructure.adapter.out.kernel.dto.KernelResponseDto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter implementing {@link KernelSubscriptionPort} using WebClient.
 * Queries the Kernel's commercial subscription catalog for organization service packages.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Component
public class WebClientSubscriptionAdapter implements KernelSubscriptionPort {

    private final WebClient webClient;

    public WebClientSubscriptionAdapter(@Qualifier("kernelWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public Optional<KernelSubscription> getSubscription(UUID entityId, String userToken) {
        return webClient.get()
                .uri("/api/organizations/{orgId}/commercial-subscriptions/active", entityId)
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userToken))
                .retrieve()
                .onStatus(status -> status.value() == 404, resp -> Mono.empty())
                .onStatus(HttpStatusCode::isError, resp -> resp.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException("Kernel subscription fetch failed: " + body))))
                .bodyToMono(new ParameterizedTypeReference<KernelResponseDto<KernelSubscriptionDto>>() {})
                .map(response -> Optional.ofNullable(response.getData()).map(KernelSubscriptionDto::toDomain))
                .onErrorResume(e -> Mono.just(Optional.empty()))
                .defaultIfEmpty(Optional.empty())
                .block();
    }

    private String formatBearerToken(String token) {
        if (token == null || token.isBlank()) return "";
        String t = token.trim();
        return t.toLowerCase().startsWith("bearer ") ? t : "Bearer " + t;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class KernelSubscriptionDto {
        @JsonProperty("id")
        private UUID id;
        @JsonProperty("organizationId")
        private UUID organizationId;
        @JsonProperty("planCode")
        private String planCode;
        @JsonProperty("status")
        private String status;
        @JsonProperty("maxPlatforms")
        private int maxPlatforms;
        @JsonProperty("maxObjects")
        private int maxObjects;
        @JsonProperty("maxParameters")
        private int maxParameters;
        @JsonProperty("expiresAt")
        private String expiresAt;

        public KernelSubscription toDomain() {
            Instant expiry = null;
            if (expiresAt != null) {
                try {
                    expiry = Instant.parse(expiresAt);
                } catch (Exception ignored) {}
            }
            return new KernelSubscription(
                    id != null ? id : UUID.randomUUID(),
                    organizationId != null ? organizationId : UUID.randomUUID(),
                    planCode,
                    status != null ? status : "ACTIVE",
                    maxPlatforms > 0 ? maxPlatforms : 10,
                    maxObjects > 0 ? maxObjects : 50,
                    maxParameters > 0 ? maxParameters : 5,
                    expiry
            );
        }
    }
}
