package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * A single webhook HTTP delivery attempt for audit and troubleshooting.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class WebhookDelivery {

    private final UUID id;
    private final UUID platform_id;
    private final UUID alert_id;
    private final String statut;
    private final Integer http_code;
    private final int attempt;
    private final int max_attempts;
    private final Instant delivered_at;
    private final String error_message;
    private final String payload_type;

    public WebhookDelivery(
            UUID id,
            UUID platform_id,
            UUID alert_id,
            String statut,
            Integer http_code,
            int attempt,
            int max_attempts,
            Instant delivered_at,
            String error_message,
            String payload_type
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Delivery ID cannot be null");
        }
        if (platform_id == null) {
            throw new IllegalArgumentException("Platform ID cannot be null");
        }
        if (statut == null || statut.isBlank()) {
            throw new IllegalArgumentException("Delivery status cannot be blank");
        }
        if (attempt < 1 || max_attempts < 1) {
            throw new IllegalArgumentException("Attempt counters must be positive");
        }
        if (delivered_at == null) {
            throw new IllegalArgumentException("Delivery timestamp cannot be null");
        }
        if (payload_type == null || payload_type.isBlank()) {
            throw new IllegalArgumentException("Payload type cannot be blank");
        }
        this.id = id;
        this.platform_id = platform_id;
        this.alert_id = alert_id;
        this.statut = statut;
        this.http_code = http_code;
        this.attempt = attempt;
        this.max_attempts = max_attempts;
        this.delivered_at = delivered_at;
        this.error_message = error_message;
        this.payload_type = payload_type;
    }

    public static WebhookDelivery recordAttempt(
            UUID platform_id,
            UUID alert_id,
            String statut,
            Integer http_code,
            int attempt,
            int max_attempts,
            String error_message,
            String payload_type
    ) {
        return new WebhookDelivery(
                UUID.randomUUID(),
                platform_id,
                alert_id,
                statut,
                http_code,
                attempt,
                max_attempts,
                Instant.now(),
                error_message,
                payload_type
        );
    }

    public UUID id() {
        return id;
    }

    public UUID platformId() {
        return platform_id;
    }

    public UUID alertId() {
        return alert_id;
    }

    public String statut() {
        return statut;
    }

    public Integer httpCode() {
        return http_code;
    }

    public int attempt() {
        return attempt;
    }

    public int maxAttempts() {
        return max_attempts;
    }

    public Instant deliveredAt() {
        return delivered_at;
    }

    public String errorMessage() {
        return error_message;
    }

    public String payloadType() {
        return payload_type;
    }
}
