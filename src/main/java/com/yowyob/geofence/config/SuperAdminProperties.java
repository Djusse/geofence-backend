package com.yowyob.geofence.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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

    /** Identifiants posés à la création du compte, jamais réappliqués ensuite. */
    @NotBlank
    private String email = "admin@yowfencer.com";
    @NotBlank
    private String password = "MotDePasse";

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getMaxActive() {
        return max_active;
    }

    public void setMaxActive(int max_active) {
        this.max_active = max_active;
    }
}
