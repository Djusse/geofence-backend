package com.yowyob.geofence.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

/**
 * Configuration for measurement ingestion and storage optimization.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Validated
@ConfigurationProperties(prefix = "geofence.ingestion")
public class IngestionProperties {

    /** Minimum great-circle distance (m) between two stored GEOSPATIAL points. */
    @Positive
    private double geospatialMinDistanceMeters = 10.0;

    /**
     * Absolute base URL of the measurement ingestion endpoint, including the
     * {@code /mesures} segment. It is embedded in every QR payload, so it must
     * point to the instance that actually receives the measurements.
     */
    private String baseUrl = "http://localhost:8080/v1/mesures";

    public double getGeospatialMinDistanceMeters() {
        return geospatialMinDistanceMeters;
    }

    public void setGeospatialMinDistanceMeters(double geospatialMinDistanceMeters) {
        this.geospatialMinDistanceMeters = geospatialMinDistanceMeters;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * Builds the canonical ingestion URL for one object and its device API key.
     */
    public String buildDeviceIngestionUrl(UUID objectId, String apiKey) {
        String base = (baseUrl == null || baseUrl.isBlank()) ? "/v1/mesures" : baseUrl.trim();
        if (base.startsWith("/")) { // no public URL configured: development machine
            base = "http://localhost:8080" + base;
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (!base.endsWith("/mesures")) {
            base = base + "/mesures";
        }
        return base + "/" + objectId + "?apiKey=" + (apiKey == null ? "" : apiKey);
    }
}
