package com.yowyob.geofence.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * External configuration properties for Elasticsearch.
 *
 * <p>Mapped from the {@code geofence.elasticsearch} prefix in {@code application.yaml}.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@ConfigurationProperties(prefix = "geofence.elasticsearch")
public class ElasticsearchProperties {

    /** Comma-separated list of Elasticsearch node URIs. */
    private String uris = "http://localhost:9200";

    /** Index name for platform objects. */
    private String objectsIndex = "geofence-objects";

    public String getUris() { return uris; }
    public void setUris(String uris) { this.uris = uris; }

    public String getObjectsIndex() { return objectsIndex; }
    public void setObjectsIndex(String objectsIndex) { this.objectsIndex = objectsIndex; }
}
