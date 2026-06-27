package com.yowyob.geofence.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import reactor.kafka.receiver.KafkaReceiver;
import reactor.kafka.receiver.ReceiverOptions;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderOptions;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Reactive Kafka producer and consumer configuration.
 *
 * <p>Uses Reactor Kafka for fully non-blocking message publishing and consumption.
 * The producer is used by the measurement ingestion HTTP endpoint to immediately
 * forward events to Kafka. The consumer runs in the background and delegates
 * to the domain's {@link com.yowyob.geofence.application.service.IngestionTransactionService}.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Configuration
@EnableConfigurationProperties(KafkaProperties.class)
public class KafkaConfig {

    private final KafkaProperties kafkaProperties;

    public KafkaConfig(KafkaProperties kafkaProperties) {
        this.kafkaProperties = kafkaProperties;
    }

    // ─── Producer ────────────────────────────────────────────────────────────

    @Bean
    public KafkaSender<String, Object> kafkaSender() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaProperties.getBootstrapServers());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        props.put(ProducerConfig.ACKS_CONFIG, "1");               // Fast write, single replica ack
        props.put(ProducerConfig.LINGER_MS_CONFIG, 5);             // Micro-batching for throughput
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, 65536);        // 64 KB batch
        props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "snappy");
        SenderOptions<String, Object> senderOptions = SenderOptions.create(props);
        return KafkaSender.create(senderOptions);
    }

    // ─── Consumer (measurements) ─────────────────────────────────────────────

    @Bean
    public ReceiverOptions<String, Object> measurementsReceiverOptions() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaProperties.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, kafkaProperties.getIngestionGroupId());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);  // Manual commit for reliability
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "com.yowyob.geofence.*");
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, "java.util.Map");

        return ReceiverOptions.<String, Object>create(props)
                .subscription(Collections.singleton(kafkaProperties.getMeasurementsTopic()));
    }

    @Bean
    public KafkaReceiver<String, Object> measurementsReceiver(
            ReceiverOptions<String, Object> measurementsReceiverOptions
    ) {
        return KafkaReceiver.create(measurementsReceiverOptions);
    }
}
