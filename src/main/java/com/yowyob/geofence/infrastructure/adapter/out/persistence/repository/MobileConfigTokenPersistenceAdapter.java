package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.MobileConfigToken;
import com.yowyob.geofence.domain.port.out.MobileConfigTokenPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.MobileConfigTokenPersistenceMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for short-lived mobile pairing configuration tokens (L8).
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
@Component
public class MobileConfigTokenPersistenceAdapter implements MobileConfigTokenPersistencePort {

    private final MobileConfigTokenJpaRepository mobile_config_token_jpa_repository;
    private final MobileConfigTokenPersistenceMapper mobile_config_token_persistence_mapper;

    public MobileConfigTokenPersistenceAdapter(
            MobileConfigTokenJpaRepository mobile_config_token_jpa_repository,
            MobileConfigTokenPersistenceMapper mobile_config_token_persistence_mapper
    ) {
        this.mobile_config_token_jpa_repository = mobile_config_token_jpa_repository;
        this.mobile_config_token_persistence_mapper = mobile_config_token_persistence_mapper;
    }

    @Override
    public MobileConfigToken save(MobileConfigToken token) {
        return mobile_config_token_persistence_mapper.toDomain(
                mobile_config_token_jpa_repository.save(mobile_config_token_persistence_mapper.toEntity(token))
        );
    }

    @Override
    public Optional<MobileConfigToken> findByHash(String token_hash) {
        if (token_hash == null || token_hash.isBlank()) {
            return Optional.empty();
        }
        return mobile_config_token_jpa_repository.findByTokenHash(token_hash)
                .map(mobile_config_token_persistence_mapper::toDomain);
    }

    @Override
    public Optional<MobileConfigToken> findById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return mobile_config_token_jpa_repository.findById(id)
                .map(mobile_config_token_persistence_mapper::toDomain);
    }

    @Override
    public List<MobileConfigToken> findAllByDeviceId(UUID device_id) {
        if (device_id == null) {
            return List.of();
        }
        return mobile_config_token_jpa_repository.findAllByDeviceId(device_id).stream()
                .map(mobile_config_token_persistence_mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<MobileConfigToken> findLatestUsableByDeviceId(UUID device_id) {
        if (device_id == null) {
            return Optional.empty();
        }
        return mobile_config_token_jpa_repository.findUsableByDeviceId(device_id, Instant.now()).stream()
                .findFirst()
                .map(mobile_config_token_persistence_mapper::toDomain);
    }

    @Override
    @Transactional
    public void revokeAllByDeviceId(UUID device_id) {
        if (device_id == null) {
            return;
        }
        mobile_config_token_jpa_repository.revokeAllByDeviceId(device_id, Instant.now());
    }
}
