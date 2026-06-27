package com.yowyob.geofence.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration properties for integrating with the external Kernel API.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Validated
@ConfigurationProperties(prefix = "geofence.kernel")
public class KernelProperties {

    @NotBlank
    private String base_url = "https://kernel-core.yowyob.com";

    @Min(1)
    private int timeout_seconds = 5;

    public String getBaseUrl() {
        return base_url;
    }

    public void setBaseUrl(String base_url) {
        this.base_url = base_url;
    }

    public int getTimeoutSeconds() {
        return timeout_seconds;
    }

    public void setTimeoutSeconds(int timeout_seconds) {
        this.timeout_seconds = timeout_seconds;
    }
}
