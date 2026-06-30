package com.yowyob.geofence.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * JWT signing and lifetime configuration for the {@code /v1} façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Validated
@ConfigurationProperties(prefix = "geofence.jwt")
public class JwtProperties {

    @NotBlank
    private String secret = "change-me-in-production-use-env-var";

    @Min(1)
    private long expiration_days = 7;

    @Min(1)
    private long refresh_grace_hours = 24;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getExpirationDays() {
        return expiration_days;
    }

    public void setExpirationDays(long expiration_days) {
        this.expiration_days = expiration_days;
    }

    public long getRefreshGraceHours() {
        return refresh_grace_hours;
    }

    public void setRefreshGraceHours(long refresh_grace_hours) {
        this.refresh_grace_hours = refresh_grace_hours;
    }
}
