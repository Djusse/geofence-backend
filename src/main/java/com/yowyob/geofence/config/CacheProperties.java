package com.yowyob.geofence.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cache backend selection and Redis key prefix.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@ConfigurationProperties(prefix = "geofence.cache")
public class CacheProperties {

    /** {@code redis} uses Redis; {@code none} disables caching (DB only). */
    private String type = "redis";

    private String keyPrefix = "geofence";

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }

    public boolean redisEnabled() {
        return "redis".equalsIgnoreCase(type);
    }
}
