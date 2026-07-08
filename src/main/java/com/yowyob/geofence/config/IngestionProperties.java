package com.yowyob.geofence.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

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

    public double getGeospatialMinDistanceMeters() {
        return geospatialMinDistanceMeters;
    }

    public void setGeospatialMinDistanceMeters(double geospatialMinDistanceMeters) {
        this.geospatialMinDistanceMeters = geospatialMinDistanceMeters;
    }
}
