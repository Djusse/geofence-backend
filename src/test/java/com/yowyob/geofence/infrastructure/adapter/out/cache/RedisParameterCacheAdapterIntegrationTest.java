package com.yowyob.geofence.infrastructure.adapter.out.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.yowyob.geofence.config.CacheProperties;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.StringParameter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests against a real Redis instance (Testcontainers).
 */
@Testcontainers(disabledWithoutDocker = true)
class RedisParameterCacheAdapterIntegrationTest {

    private static final DockerImageName REDIS_IMAGE = DockerImageName.parse("redis:7-alpine");

    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS = new GenericContainer<>(REDIS_IMAGE).withExposedPorts(6379);

    private LettuceConnectionFactory connectionFactory;
    private StringRedisTemplate redisTemplate;
    private RedisParameterCacheAdapter adapter;

    @BeforeEach
    void setUp() {
        connectionFactory = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
        connectionFactory.afterPropertiesSet();
        redisTemplate = new StringRedisTemplate(connectionFactory);
        redisTemplate.afterPropertiesSet();

        CacheProperties properties = new CacheProperties();
        properties.setKeyPrefix("test-geofence");
        properties.setType("redis");

        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        adapter = new RedisParameterCacheAdapter(
                redisTemplate, objectMapper, new ParameterCacheMapper(), properties
        );
    }

    @AfterEach
    void tearDown() {
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
        connectionFactory.destroy();
    }

    @Test
    void roundTripsObjectParameters() {
        UUID objectId = UUID.randomUUID();
        NumericParameter numeric = NumericParameter.create(objectId, "temp", "{}", BigDecimal.ONE);
        StringParameter string = StringParameter.create(objectId, "status", "OK");

        adapter.putObjectParameters(objectId, List.of(numeric, string));

        var loaded = adapter.getObjectParameters(objectId);
        assertThat(loaded).isPresent();
        assertThat(loaded.orElseThrow()).hasSize(2);
        assertThat(loaded.orElseThrow())
                .anyMatch(p -> p.name().equals("temp") && p.parameter_type() == ParameterType.NUMERIC);
        assertThat(loaded.orElseThrow())
                .anyMatch(p -> p.name().equals("status") && p.parameter_type() == ParameterType.STRING);

        adapter.evictObjectParameters(objectId);
        assertThat(adapter.getObjectParameters(objectId)).isEmpty();
    }
}
