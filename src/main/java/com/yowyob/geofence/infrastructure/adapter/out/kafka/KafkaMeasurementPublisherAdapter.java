package com.yowyob.geofence.infrastructure.adapter.out.kafka;

import com.yowyob.geofence.config.KafkaProperties;
import com.yowyob.geofence.domain.port.out.MeasurementEventPublisherPort;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Reactive Kafka adapter implementing {@link MeasurementEventPublisherPort}.
 *
 * <p>Uses a non-blocking {@link KafkaSender} to forward measurement payloads
 * to the {@code geofence.measurements} Kafka topic. The send is fire-and-forget
 * from the HTTP thread's perspective — the result is logged asynchronously.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Component
public class KafkaMeasurementPublisherAdapter implements MeasurementEventPublisherPort {

    private static final Logger log = LoggerFactory.getLogger(KafkaMeasurementPublisherAdapter.class);

    private final KafkaSender<String, Object> kafkaSender;
    private final String measurementsTopic;

    public KafkaMeasurementPublisherAdapter(
            KafkaSender<String, Object> kafkaSender,
            KafkaProperties kafkaProperties
    ) {
        this.kafkaSender = kafkaSender;
        this.measurementsTopic = kafkaProperties.getMeasurementsTopic();
    }

    @Override
    public void publish(UUID objectId, Map<String, Object> values, String apiKey) {
        Map<String, Object> event = new HashMap<>();
        event.put("objectId", objectId.toString());
        event.put("values", values);
        event.put("apiKey", apiKey);
        event.put("timestamp", System.currentTimeMillis());

        ProducerRecord<String, Object> record =
                new ProducerRecord<>(measurementsTopic, objectId.toString(), event);

        kafkaSender.send(
                reactor.core.publisher.Mono.just(SenderRecord.create(record, objectId.toString()))
        )
        .doOnNext(result -> log.debug("Measurement event published to Kafka, objectId={}, offset={}",
                objectId, result.recordMetadata().offset()))
        .doOnError(e -> log.error("Failed to publish measurement event to Kafka, objectId={}: {}",
                objectId, e.getMessage()))
        .subscribe();
    }
}
