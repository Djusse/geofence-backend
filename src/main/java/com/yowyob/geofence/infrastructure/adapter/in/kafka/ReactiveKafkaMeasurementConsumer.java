package com.yowyob.geofence.infrastructure.adapter.in.kafka;

import com.yowyob.geofence.application.service.MeasurementIngestionService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.kafka.receiver.KafkaReceiver;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Reactive Kafka consumer for the {@code geofence.measurements} topic.
 *
 * <p>Runs as a permanent background subscription on a Project Reactor scheduler.
 * Each received record is passed to {@link MeasurementIngestionService} for
 * transactional processing. Offsets are committed after successful processing.
 * On error, the record is logged and skipped to avoid blocking the consumer group.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Component
public class ReactiveKafkaMeasurementConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReactiveKafkaMeasurementConsumer.class);

    private final KafkaReceiver<String, Object> kafkaReceiver;
    private final MeasurementIngestionService ingestionService;
    private Disposable subscription;

    public ReactiveKafkaMeasurementConsumer(
            KafkaReceiver<String, Object> kafkaReceiver,
            MeasurementIngestionService ingestionService
    ) {
        this.kafkaReceiver = kafkaReceiver;
        this.ingestionService = ingestionService;
    }

    @PostConstruct
    public void startListening() {
        log.info("Starting reactive Kafka consumer for measurement events...");
        subscription = kafkaReceiver.receive()
                .flatMap(record -> {
                    try {
                        Object payload = record.value();
                        if (payload instanceof Map<?, ?> rawMap) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> event = (Map<String, Object>) rawMap;

                            String objectIdStr = (String) event.get("objectId");
                            @SuppressWarnings("unchecked")
                            Map<String, Object> values = (Map<String, Object>) event.get("values");
                            Object tsObj = event.get("timestamp");
                            Instant recordedAt = tsObj instanceof Number n
                                    ? Instant.ofEpochMilli(n.longValue())
                                    : Instant.now();

                            UUID objectId = UUID.fromString(objectIdStr);
                            ingestionService.ingest(objectId, values, recordedAt);
                            log.debug("Successfully processed measurement event from Kafka, objectId={}", objectId);
                        }
                        return Mono.fromRunnable(record.receiverOffset()::acknowledge);
                    } catch (Exception e) {
                        log.error("Error processing Kafka measurement record (skipping): {}", e.getMessage(), e);
                        record.receiverOffset().acknowledge();
                        return Mono.empty();
                    }
                })
                .doOnError(e -> log.error("Kafka consumer stream error: {}", e.getMessage(), e))
                .subscribe();
    }

    @PreDestroy
    public void stopListening() {
        if (subscription != null && !subscription.isDisposed()) {
            log.info("Shutting down reactive Kafka measurement consumer.");
            subscription.dispose();
        }
    }
}
