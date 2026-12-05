package com.yowyob.geofence.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration of the mobile pairing token flow (L8).
 *
 * <p>A pairing QR no longer embeds the whole configuration JSON: it embeds a
 * short URL pointing at {@code GET /v1/config-mobile/{token}}. These settings
 * control the absolute base used to build that URL, the default lifetime of a
 * token, and how many live tokens a single device may accumulate.</p>
 *
 * <p>{@code geofence.mobile-config.public-base-url} must be the address the
 * phone can reach (the API itself, not the web frontend). When left empty the
 * minted URL is relative and the caller is expected to prefix it with its own
 * API base.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
@Validated
@ConfigurationProperties(prefix = "geofence.mobile-config")
public class MobileConfigProperties {

    /** Absolute base URL of this API (e.g. {@code https://api.example.com}). Empty = relative URLs. */
    private String publicBaseUrl = "";

    /** Path prefix of the public resolution endpoint. */
    private String path = "/v1/config-mobile";

    /** Lifetime of a token minted without an explicit duration, in days. */
    @Min(1)
    private int defaultValidityDays = 30;

    /**
     * Live tokens kept per device. Older ones are revoked on each mint so a
     * device cannot accumulate an unbounded set of usable links.
     */
    @Min(1)
    private int maxActiveTokensPerDevice = 5;

    public String getPublicBaseUrl() {
        return publicBaseUrl;
    }

    public void setPublicBaseUrl(String publicBaseUrl) {
        this.publicBaseUrl = publicBaseUrl;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public int getDefaultValidityDays() {
        return defaultValidityDays;
    }

    public void setDefaultValidityDays(int defaultValidityDays) {
        this.defaultValidityDays = defaultValidityDays;
    }

    public int getMaxActiveTokensPerDevice() {
        return maxActiveTokensPerDevice;
    }

    public void setMaxActiveTokensPerDevice(int maxActiveTokensPerDevice) {
        this.maxActiveTokensPerDevice = maxActiveTokensPerDevice;
    }

    /**
     * Builds the public URL a QR code must carry for the given raw token.
     *
     * <p>Exactly one slash separates the base, the path and the token, so the
     * produced value stays stable no matter how the base or path were written in
     * configuration.</p>
     */
    public String buildConfigUrl(String raw_token) {
        String base = (publicBaseUrl == null || publicBaseUrl.isBlank()) ? "" : publicBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }

        String prefix = (path == null || path.isBlank()) ? "/v1/config-mobile" : path.trim();
        if (!prefix.startsWith("/")) {
            prefix = "/" + prefix;
        }
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }

        return base + prefix + "/" + (raw_token == null ? "" : raw_token.trim());
    }
}
