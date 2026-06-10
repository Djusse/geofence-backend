package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;

/**
 * Embeddable JPA entity representing a Webhook configuration,
 * including extended delivery settings (max attempts, email alert).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Embeddable
public class WebhookEntity {

    @Column(name = "webhook_url")
    private String url;

    @Column(name = "webhook_secret")
    private String secret;

    @Column(name = "webhook_active")
    private Boolean active;

    @Column(name = "webhook_created_at")
    private Instant createdAt;

    @Column(name = "webhook_max_attempts")
    private Integer maxAttempts;

    @Column(name = "webhook_email_alert")
    private Boolean emailAlert;

    public WebhookEntity() {
    }

    public WebhookEntity(String url, String secret, Boolean active, Instant createdAt,
                         Integer maxAttempts, Boolean emailAlert) {
        this.url = url;
        this.secret = secret;
        this.active = active;
        this.createdAt = createdAt;
        this.maxAttempts = maxAttempts;
        this.emailAlert = emailAlert;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(Integer maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public Boolean getEmailAlert() {
        return emailAlert;
    }

    public void setEmailAlert(Boolean emailAlert) {
        this.emailAlert = emailAlert;
    }
}
