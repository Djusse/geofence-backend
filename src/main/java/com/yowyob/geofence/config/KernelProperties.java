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

    private String client_id;
    private String api_key;
    private String tenant_id;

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

    public String getClientId() {
        return client_id;
    }

    public void setClientId(String client_id) {
        this.client_id = client_id;
    }

    public String getApiKey() {
        return api_key;
    }

    public void setApiKey(String api_key) {
        this.api_key = api_key;
    }

    public String getTenantId() {
        return tenant_id;
    }

    public void setTenantId(String tenant_id) {
        this.tenant_id = tenant_id;
    }
}
