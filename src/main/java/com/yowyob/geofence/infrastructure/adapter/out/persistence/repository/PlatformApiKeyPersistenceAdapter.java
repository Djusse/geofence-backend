package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.PlatformApiKey;
import com.yowyob.geofence.domain.port.out.PlatformApiKeyPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.PlatformApiKeyPersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter for platform API keys.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class PlatformApiKeyPersistenceAdapter implements PlatformApiKeyPersistencePort {

    private final PlatformApiKeyJpaRepository platform_api_key_jpa_repository;
    private final PlatformApiKeyPersistenceMapper platform_api_key_persistence_mapper;

    public PlatformApiKeyPersistenceAdapter(
            PlatformApiKeyJpaRepository platform_api_key_jpa_repository,
            PlatformApiKeyPersistenceMapper platform_api_key_persistence_mapper
    ) {
        this.platform_api_key_jpa_repository = platform_api_key_jpa_repository;
        this.platform_api_key_persistence_mapper = platform_api_key_persistence_mapper;
    }

    @Override
    public PlatformApiKey save(PlatformApiKey api_key) {
        return platform_api_key_persistence_mapper.toDomain(
                platform_api_key_jpa_repository.save(platform_api_key_persistence_mapper.toEntity(api_key))
        );
    }

    @Override
    public Optional<PlatformApiKey> findById(UUID id) {
        return platform_api_key_jpa_repository.findById(id).map(platform_api_key_persistence_mapper::toDomain);
    }

    @Override
    public List<PlatformApiKey> findAllByPlatformId(UUID platform_id) {
        return platform_api_key_jpa_repository.findAllByPlatformId(platform_id).stream()
                .map(platform_api_key_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<PlatformApiKey> findByApiKey(String api_key) {
        return platform_api_key_jpa_repository.findByApiKey(api_key).map(platform_api_key_persistence_mapper::toDomain);
    }
}
