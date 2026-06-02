package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;

/**
 * Embeddable JPA entity representing a Webhook configuration.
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

    public WebhookEntity() {
    }

    public WebhookEntity(String url, String secret, Boolean active, Instant createdAt) {
        this.url = url;
        this.secret = secret;
        this.active = active;
        this.createdAt = createdAt;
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
}
