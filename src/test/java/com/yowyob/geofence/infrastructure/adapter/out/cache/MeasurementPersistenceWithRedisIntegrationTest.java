package com.yowyob.geofence.infrastructure.adapter.out.cache;

import com.yowyob.geofence.application.service.NumericMeasurementStorageAgentService;
import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.StorageOutcome;
import com.yowyob.geofence.domain.port.out.ParameterCachePort;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves that measurements are still persisted in PostgreSQL/H2 while Redis
 * caches the last stored value for the ingestion hot path.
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
    private NumericMeasurementStorageAgentService numericStorageAgent;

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
    void persistsFirstMeasurementInDatabaseAndRedis() {
        ParameterMeasurement candidate = ParameterMeasurement.numeric(
                parameter.id(), new BigDecimal("22.0"), null, Instant.now()
        );

        MeasurementStorageResult result = numericStorageAgent.storeIfSignificant(parameter, candidate);

        assertThat(result.outcome()).isEqualTo(StorageOutcome.STORED);
        assertThat(measurementRepository.count()).isEqualTo(1);
        assertThat(measurementRepository.findAll().getFirst().getNumericValue())
                .isEqualByComparingTo("22.0");

        assertThat(parameterCache.getLastStoredMeasurement(parameter.id()))
                .isPresent()
                .get()
                .extracting(ParameterMeasurement::numericValue)
                .isEqualTo(new BigDecimal("22.0"));

        assertThat(redisTemplate.hasKey("it-geofence:param:" + parameter.id() + ":last-measurement"))
                .isTrue();
    }

    @Test
    void skipsSecondPersistenceButKeepsDatabaseRowAndUsesRedisForComparison() {
        numericStorageAgent.storeIfSignificant(
                parameter,
                ParameterMeasurement.numeric(parameter.id(), new BigDecimal("30"), null, Instant.now())
        );
        assertThat(measurementRepository.count()).isEqualTo(1);

        MeasurementStorageResult skipped = numericStorageAgent.storeIfSignificant(
                parameter,
                ParameterMeasurement.numeric(parameter.id(), new BigDecimal("30.2"), null, Instant.now())
        );

        assertThat(skipped.outcome()).isEqualTo(StorageOutcome.SKIPPED_STORAGE);
        assertThat(measurementRepository.count()).isEqualTo(1);

        assertThat(parameterCache.getLastStoredMeasurement(parameter.id()))
                .isPresent()
                .get()
                .extracting(ParameterMeasurement::numericValue)
                .isEqualTo(new BigDecimal("30"));
    }

    @Test
    void persistsSignificantChangeInDatabaseAndUpdatesRedis() {
        numericStorageAgent.storeIfSignificant(
                parameter,
                ParameterMeasurement.numeric(parameter.id(), new BigDecimal("10"), null, Instant.now())
        );

        MeasurementStorageResult second = numericStorageAgent.storeIfSignificant(
                parameter,
                ParameterMeasurement.numeric(parameter.id(), new BigDecimal("11"), null, Instant.now())
        );

        assertThat(second.outcome()).isEqualTo(StorageOutcome.STORED);
        assertThat(measurementRepository.count()).isEqualTo(2);

        assertThat(parameterCache.getLastStoredMeasurement(parameter.id()))
                .isPresent()
                .get()
                .extracting(ParameterMeasurement::numericValue)
                .isEqualTo(new BigDecimal("11"));
    }
}
