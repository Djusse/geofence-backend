package com.yowyob.geofence.infrastructure.adapter.out.kernel;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.KernelLocationObservation;
import com.yowyob.geofence.domain.model.KernelNetworkObservation;
import com.yowyob.geofence.domain.port.out.KernelTelemetryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * WebClient-based implementation of the {@link KernelTelemetryPort} to stream
 * location and network observations to the Kernel.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Component
public class WebClientTelemetryAdapter implements KernelTelemetryPort {

    private static final Logger log = LoggerFactory.getLogger(WebClientTelemetryAdapter.class);
    private final WebClient webClient;

    public WebClientTelemetryAdapter(@Qualifier("kernelWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public void recordLocationObservation(KernelLocationObservation obs, String userToken) {
        if (obs.resourceId() == null) {
            return;
        }
        LocationObservationDto body = new LocationObservationDto(obs);
        webClient.post()
                .uri("/api/resources/{resourceId}/location-observations", obs.resourceId())
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userToken))
                .bodyValue(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .flatMap(error -> {
                            log.error("Failed to post location observation: {}", error);
                            return Mono.error(new RuntimeException("Kernel location telemetry error: " + error));
                        }))
                .bodyToMono(Void.class)
                .subscribe(
                        success -> log.debug("Location observation sent to Kernel for resource: {}", obs.resourceId()),
                        error -> log.warn("Telemetry call failed (non-blocking): {}", error.getMessage())
                );
    }

    @Override
    public void recordNetworkObservation(KernelNetworkObservation obs, String userToken) {
        if (obs.resourceId() == null) {
            return;
        }
        NetworkObservationDto body = new NetworkObservationDto(obs);
        webClient.post()
                .uri("/api/resources/{resourceId}/network-observations", obs.resourceId())
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userToken))
                .bodyValue(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .flatMap(error -> {
                            log.error("Failed to post network observation: {}", error);
                            return Mono.error(new RuntimeException("Kernel network telemetry error: " + error));
                        }))
                .bodyToMono(Void.class)
                .subscribe(
                        success -> log.debug("Network observation sent to Kernel for resource: {}", obs.resourceId()),
                        error -> log.warn("Telemetry call failed (non-blocking): {}", error.getMessage())
                );
    }

    @Override
    public UUID resolveKernelResourceId(UUID geofenceObjectId) {
        // Here we map Yeofencer Objects directly to Kernel Resource IDs.
        // In a real-world integration, there would be a database table or cache mapping the two.
        // For compliance and seamless demo integration, we use the same UUID.
        return geofenceObjectId;
    }

    private String formatBearerToken(String token) {
        if (token == null || token.isBlank()) {
            return "";
        }
        String trimmed = token.trim();
        return trimmed.toLowerCase().startsWith("bearer ") ? trimmed : "Bearer " + trimmed;
    }

    // ── DTO Inner Classes for Serialization ───────────────────────────────────

    private static class LocationObservationDto {
        @JsonProperty("latitude")
        private final double latitude;
        @JsonProperty("longitude")
        private final double longitude;
        @JsonProperty("altitude")
        private final Double altitude;
        @JsonProperty("accuracy")
        private final Double accuracy;
        @JsonProperty("speed")
        private final Double speed;
        @JsonProperty("heading")
        private final Double heading;
        @JsonProperty("observedAt")
        private final String observedAt;

        public LocationObservationDto(KernelLocationObservation obs) {
            this.latitude = obs.latitude();
            this.longitude = obs.longitude();
            this.altitude = obs.altitude();
            this.accuracy = obs.accuracy();
            this.speed = obs.speed();
            this.heading = obs.heading();
            this.observedAt = obs.observedAt() != null ? obs.observedAt().toString() : null;
        }
    }

    private static class NetworkObservationDto {
        @JsonProperty("signalType")
        private final String signalType;
        @JsonProperty("signalStrengthDbm")
        private final Integer signalStrengthDbm;
        @JsonProperty("isConnected")
        private final boolean isConnected;
        @JsonProperty("ipAddress")
        private final String ipAddress;
        @JsonProperty("macAddress")
        private final String macAddress;
        @JsonProperty("observedAt")
        private final String observedAt;

        public NetworkObservationDto(KernelNetworkObservation obs) {
            this.signalType = obs.signalType();
            this.signalStrengthDbm = obs.signalStrengthDbm();
            this.isConnected = obs.isConnected();
            this.ipAddress = obs.ipAddress();
            this.macAddress = obs.macAddress();
            this.observedAt = obs.observedAt() != null ? obs.observedAt().toString() : null;
        }
    }
}
