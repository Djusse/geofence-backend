package com.yowyob.geofence.infrastructure.adapter.out.cache;

import com.yowyob.geofence.application.service.IngestionTransactionService;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.out.ParameterCachePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.repository.ParameterMeasurementJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves that every reading received reaches the database, and that the history queries
 * (most recent, sampled) return them, with the Redis parameter cache enabled.
 */
@SpringBootTest
@ActiveProfiles("cache-it")
@Testcontainers(disabledWithoutDocker = true)
class MeasurementPersistenceWithRedisIntegrationTest {

    private static final DockerImageName REDIS_IMAGE = DockerImageName.parse("redis:7-alpine");

    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(REDIS_IMAGE).withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired
    private IngestionTransactionService ingestion;

    @Autowired
    private ParameterMeasurementPersistencePort measurements;

    @Autowired
    private ParameterMeasurementJpaRepository measurementRepository;

    @Autowired
    private ParameterPersistencePort parameterPersistence;

    @Autowired
    private PlatformObjectPersistencePort objectPersistence;

    @Autowired
    private ParameterCachePort parameterCache;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private UUID platformId;
    private UUID objectId;
    private NumericParameter parameter;

    @BeforeEach
    void setUp() {
        measurementRepository.deleteAll();
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();

        platformId = UUID.randomUUID();
        PlatformObject object = objectPersistence.save(
                PlatformObject.create(platformId, "Test object", UUID.randomUUID())
        );
        objectId = object.id();
        parameter = (NumericParameter) parameterPersistence.save(
                NumericParameter.create(objectId, "temperature", "{}", new BigDecimal("0.5"))
        );
    }

    @Test
    void storesEveryRepeatedReading() {
        Instant start = Instant.parse("2026-12-28T10:00:00Z");
        for (int i = 0; i < 5; i++) {
            ingestion.ingest(objectId, Map.of("temperature", 22), start.plusSeconds(i));
        }

        assertThat(measurements.findLastBetween(parameter.id(), start, start.plusSeconds(60), 3))
                .extracting(ParameterMeasurement::recordedAt)
                .containsExactly(start.plusSeconds(2), start.plusSeconds(3), start.plusSeconds(4));
        assertThat(measurements.countBetween(parameter.id(), start, start.plusSeconds(60))).isEqualTo(5);
        assertThat(parameterCache.getObjectParameters(objectId).orElseThrow().getFirst().last_value()).isEqualTo("22");
    }

    @Test
    void samplingCoversThePeriodAndKeepsThePeak() {
        Instant start = Instant.parse("2026-12-28T10:00:00Z");
        for (int i = 0; i < 200; i++) {
            measurements.save(ParameterMeasurement.numeric(
                    parameter.id(), new BigDecimal(i == 137 ? "99" : "20"), null, start.plusSeconds(i)));
        }

        List<ParameterMeasurement> sample = measurements.findSampledBetween(parameter.id(), start, start.plusSeconds(500), 20);

        assertThat(sample).hasSizeBetween(10, 20);
        assertThat(sample).isSortedAccordingTo(Comparator.comparing(ParameterMeasurement::recordedAt));
        assertThat(sample.getFirst().recordedAt()).isEqualTo(start);
        assertThat(sample.getLast().recordedAt()).isEqualTo(start.plusSeconds(199));
        assertThat(sample).filteredOn(m -> m.numericValue().intValue() == 99).hasSize(1);
        assertThat(measurements.findSampledBetween(parameter.id(), start, start.plusSeconds(500), 200)).hasSize(200);
    }
}
