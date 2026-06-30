package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PlatformEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.PlatformPersistenceMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter mapping PlatformPersistencePort to JPA repository.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class PlatformPersistenceAdapter implements PlatformPersistencePort {

    private final PlatformJpaRepository platform_jpa_repository;
    private final PlatformPersistenceMapper platform_persistence_mapper;

    public PlatformPersistenceAdapter(
            PlatformJpaRepository platform_jpa_repository,
            PlatformPersistenceMapper platform_persistence_mapper
    ) {
        this.platform_jpa_repository = platform_jpa_repository;
        this.platform_persistence_mapper = platform_persistence_mapper;
    }

    @Override
    public Platform save(Platform platform) {
        PlatformEntity entity = platform_persistence_mapper.toEntity(platform);
        PlatformEntity saved = platform_jpa_repository.save(entity);
        return platform_persistence_mapper.toDomain(saved);
    }

    @Override
    public Optional<Platform> findById(UUID id) {
        return platform_jpa_repository.findById(id)
                .map(platform_persistence_mapper::toDomain);
    }

    @Override
    public Optional<Platform> findByDeveloperIdAndName(UUID developer_id, String name) {
        return platform_jpa_repository.findByDeveloperIdAndName(developer_id, name)
                .map(platform_persistence_mapper::toDomain);
    }

    @Override
    public List<Platform> findAllByDeveloperId(UUID developer_id) {
        return platform_jpa_repository.findAllByDeveloperId(developer_id).stream()
                .map(platform_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Platform> findAll() {
        return platform_jpa_repository.findAll().stream()
                .map(platform_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByDeveloperId(UUID developer_id) {
        return platform_jpa_repository.countByDeveloperId(developer_id);
    }

    @Override
    public long countByDeveloperIdAndActive(UUID developer_id, boolean active) {
        return platform_jpa_repository.countByDeveloperIdAndActive(developer_id, active);
    }

    @Override
    public long countCreatedBetween(Instant from, Instant to) {
        return platform_jpa_repository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);
    }

    @Override
    public List<Platform> findRecent(int limit) {
        return platform_jpa_repository.findByOrderByCreatedAtDesc(PageRequest.of(0, limit)).stream()
                .map(platform_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }
}
