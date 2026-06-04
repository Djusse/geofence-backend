package com.yowyob.geofence.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration of super admin capacity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Validated
@ConfigurationProperties(prefix = "geofence.super-admin")
public class SuperAdminProperties {

    @Min(1)
    private int max_active = 1;

    public int getMaxActive() {
        return max_active;
    }

    public void setMaxActive(int max_active) {
        this.max_active = max_active;
    }
}
