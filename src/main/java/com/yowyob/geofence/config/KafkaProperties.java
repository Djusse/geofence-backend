package com.yowyob.geofence.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * External configuration properties for the Kafka broker.
 *
 * <p>Mapped from the {@code geofence.kafka} prefix in {@code application.yaml}.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@ConfigurationProperties(prefix = "geofence.kafka")
public class KafkaProperties {

    /** Comma-separated list of bootstrap server addresses. */
    private String bootstrapServers = "localhost:9092";

    /** Kafka topic for raw measurement events. */
    private String measurementsTopic = "geofence.measurements";

    /** Kafka topic for platform object CRUD events (used for ES indexing). */
    private String objectsTopic = "geofence.objects";

    /** Consumer group id for the measurement ingestion consumer. */
    private String ingestionGroupId = "geofence-ingestion-group";

    public String getBootstrapServers() { return bootstrapServers; }
    public void setBootstrapServers(String bootstrapServers) { this.bootstrapServers = bootstrapServers; }

    public String getMeasurementsTopic() { return measurementsTopic; }
    public void setMeasurementsTopic(String measurementsTopic) { this.measurementsTopic = measurementsTopic; }

    public String getObjectsTopic() { return objectsTopic; }
    public void setObjectsTopic(String objectsTopic) { this.objectsTopic = objectsTopic; }

    public String getIngestionGroupId() { return ingestionGroupId; }
    public void setIngestionGroupId(String ingestionGroupId) { this.ingestionGroupId = ingestionGroupId; }
}
