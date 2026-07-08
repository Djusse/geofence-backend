package com.yowyob.geofence.infrastructure.adapter.out.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.config.CacheProperties;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.port.out.ParameterCachePort;
import com.yowyob.geofence.infrastructure.adapter.out.cache.dto.CachedMeasurementDto;
import com.yowyob.geofence.infrastructure.adapter.out.cache.dto.CachedParameterDto;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Redis-backed cache for object parameters and last stored measurements.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
@ConditionalOnProperty(name = "geofence.cache.type", havingValue = "redis", matchIfMissing = true)
public class RedisParameterCacheAdapter implements ParameterCachePort {

    private static final TypeReference<List<CachedParameterDto>> PARAMETER_LIST_TYPE =
            new TypeReference<>() {};

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final ParameterCacheMapper mapper;
    private final String objectKeyPrefix;
    private final String measurementKeyPrefix;

    public RedisParameterCacheAdapter(
            StringRedisTemplate redis,
            @org.springframework.beans.factory.annotation.Qualifier("parameterCacheObjectMapper")
            ObjectMapper objectMapper,
            ParameterCacheMapper mapper,
            CacheProperties cacheProperties
    ) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.mapper = mapper;
        String prefix = cacheProperties.getKeyPrefix();
        this.objectKeyPrefix = prefix + ":object:";
        this.measurementKeyPrefix = prefix + ":param:";
    }

    @Override
    public Optional<List<ObjectParameter>> getObjectParameters(UUID objectId) {
        String json = redis.opsForValue().get(objectKey(objectId));
        if (json == null || json.isBlank()) {
            return Optional.empty();
        }
        try {
            List<CachedParameterDto> dtos = objectMapper.readValue(json, PARAMETER_LIST_TYPE);
            return Optional.of(mapper.toDomainList(dtos));
        } catch (Exception e) {
            evictObjectParameters(objectId);
            return Optional.empty();
        }
    }

    @Override
    public void putObjectParameters(UUID objectId, List<ObjectParameter> parameters) {
        try {
            List<CachedParameterDto> dtos = parameters.stream().map(mapper::toDto).toList();
            redis.opsForValue().set(objectKey(objectId), objectMapper.writeValueAsString(dtos));
        } catch (Exception ignored) {
            evictObjectParameters(objectId);
        }
    }

    @Override
    public void evictObjectParameters(UUID objectId) {
        redis.delete(objectKey(objectId));
    }

    @Override
    public Optional<ParameterMeasurement> getLastStoredMeasurement(UUID parameterId) {
        String json = redis.opsForValue().get(measurementKey(parameterId));
        if (json == null || json.isBlank()) {
            return Optional.empty();
        }
        try {
            CachedMeasurementDto dto = objectMapper.readValue(json, CachedMeasurementDto.class);
            return Optional.of(mapper.toDomain(dto));
        } catch (Exception e) {
            evictLastStoredMeasurement(parameterId);
            return Optional.empty();
        }
    }

    @Override
    public void putLastStoredMeasurement(ParameterMeasurement measurement) {
        try {
            CachedMeasurementDto dto = mapper.toDto(measurement);
            redis.opsForValue().set(
                    measurementKey(measurement.parameterId()),
                    objectMapper.writeValueAsString(dto)
            );
        } catch (Exception ignored) {
            evictLastStoredMeasurement(measurement.parameterId());
        }
    }

    @Override
    public void evictLastStoredMeasurement(UUID parameterId) {
        redis.delete(measurementKey(parameterId));
    }

    private String objectKey(UUID objectId) {
        return objectKeyPrefix + objectId + ":parameters";
    }

    private String measurementKey(UUID parameterId) {
        return measurementKeyPrefix + parameterId + ":last-measurement";
    }
}
