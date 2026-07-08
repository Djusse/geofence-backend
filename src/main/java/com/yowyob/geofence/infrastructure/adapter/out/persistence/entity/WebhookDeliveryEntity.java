package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for webhook delivery audit rows.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Entity
@Table(name = "webhook_deliveries")
public class WebhookDeliveryEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "platform_id", nullable = false)
    private UUID platformId;

    @Column(name = "alert_id")
    private UUID alertId;

    @Column(name = "statut", nullable = false, length = 16)
    private String statut;

    @Column(name = "http_code")
    private Integer httpCode;

    @Column(name = "attempt", nullable = false)
    private int attempt;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;

    @Column(name = "delivered_at", nullable = false)
    private Instant deliveredAt;

    @Column(name = "error_message", length = 512)
    private String errorMessage;

    @Column(name = "payload_type", nullable = false, length = 64)
    private String payloadType;

    public WebhookDeliveryEntity() {
    }

    public WebhookDeliveryEntity(
            UUID id,
            UUID platformId,
            UUID alertId,
            String statut,
            Integer httpCode,
            int attempt,
            int maxAttempts,
            Instant deliveredAt,
            String errorMessage,
            String payloadType
    ) {
        this.id = id;
        this.platformId = platformId;
        this.alertId = alertId;
        this.statut = statut;
        this.httpCode = httpCode;
        this.attempt = attempt;
        this.maxAttempts = maxAttempts;
        this.deliveredAt = deliveredAt;
        this.errorMessage = errorMessage;
        this.payloadType = payloadType;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getPlatformId() {
        return platformId;
    }

    public void setPlatformId(UUID platformId) {
        this.platformId = platformId;
    }

    public UUID getAlertId() {
        return alertId;
    }

    public void setAlertId(UUID alertId) {
        this.alertId = alertId;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public Integer getHttpCode() {
        return httpCode;
    }

    public void setHttpCode(Integer httpCode) {
        this.httpCode = httpCode;
    }

    public int getAttempt() {
        return attempt;
    }

    public void setAttempt(int attempt) {
        this.attempt = attempt;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getPayloadType() {
        return payloadType;
    }

    public void setPayloadType(String payloadType) {
        this.payloadType = payloadType;
    }
}
