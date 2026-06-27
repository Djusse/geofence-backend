package com.yowyob.geofence.domain.port.out;

import java.util.Map;
import java.util.UUID;

/**
 * Outbound port to publish raw measurement events to the message broker.
 *
 * <p>Implementations relay measurement payloads to a Kafka topic for
 * asynchronous processing by the ingestion consumer pipeline. This allows the
 * HTTP ingest endpoint to return {@code 202 Accepted} in <5 ms regardless of
 * database or processing load.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public interface MeasurementEventPublisherPort {

    /**
     * Publishes a raw measurement event to the message broker.
     *
     * @param objectId   the platform object identifier this measurement belongs to
     * @param values     the raw key-value measurement payload
     * @param apiKey     the device API key used to identify the source
     */
    void publish(UUID objectId, Map<String, Object> values, String apiKey);
}
