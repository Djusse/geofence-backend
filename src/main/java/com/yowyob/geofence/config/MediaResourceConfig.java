package com.yowyob.geofence.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.config.ResourceHandlerRegistry;
import org.springframework.web.reactive.config.WebFluxConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Serves stored object images straight from the filesystem through a static
 * resource handler (no controller in the request path).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Configuration
@EnableConfigurationProperties(ObjectImageProperties.class)
public class MediaResourceConfig implements WebFluxConfigurer {

    private final ObjectImageProperties properties;

    public MediaResourceConfig(ObjectImageProperties properties) {
        this.properties = properties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(properties.getStorageRoot()).toAbsolutePath().normalize();
        String pattern = properties.getUrlPathPrefix();
        if (!pattern.endsWith("/")) {
            pattern = pattern + "/";
        }
        registry.addResourceHandler(pattern + "**")
                .addResourceLocations(root.toUri().toString());
    }
}
