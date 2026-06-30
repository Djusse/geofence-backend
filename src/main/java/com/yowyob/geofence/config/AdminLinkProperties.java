package com.yowyob.geofence.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration for the SuperAdmin magic-link access system.
 * <p>
 * {@code geofence.admin.link.secret}         HMAC-SHA256 signing key (min 32 chars recommended).
 * {@code geofence.admin.link.ttl-minutes}    Nonce TTL and link validity in minutes.
 *                                             -1 (default) = permanent — nonce never expires on its own.
 *                                             Positive value = sliding TTL in minutes (e.g. 10080 = 7 days).
 * {@code geofence.admin.link.bootstrap-key}  One-time key used to generate the first link without a JWT.
 * {@code geofence.admin.link.frontend-url}   Base URL of the frontend (e.g. https://app.example.com).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-10
 */
@Component
@ConfigurationProperties(prefix = "geofence.admin.link")
public class AdminLinkProperties {

    private String secret = "change-me-admin-link-secret-min-32-chars";
    private int ttlMinutes = -1; // -1 = permanent (no expiration). Positive = sliding TTL in minutes.
    private String bootstrapKey = "";
    private String frontendUrl = "http://localhost:3000";

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }

    public int getTtlMinutes() { return ttlMinutes; }
    public void setTtlMinutes(int ttlMinutes) { this.ttlMinutes = ttlMinutes; }

    public String getBootstrapKey() { return bootstrapKey; }
    public void setBootstrapKey(String bootstrapKey) { this.bootstrapKey = bootstrapKey; }

    public String getFrontendUrl() { return frontendUrl; }
    public void setFrontendUrl(String frontendUrl) { this.frontendUrl = frontendUrl; }
}
