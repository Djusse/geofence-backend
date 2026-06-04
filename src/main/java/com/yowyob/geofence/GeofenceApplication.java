package com.yowyob.geofence;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for the Geofence Spring Boot application.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class GeofenceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GeofenceApplication.class, args);
    }

}
