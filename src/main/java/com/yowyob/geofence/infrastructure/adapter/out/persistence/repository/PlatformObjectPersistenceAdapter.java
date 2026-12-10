package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PlatformObjectEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.PlatformObjectPersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter for platform objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class PlatformObjectPersistenceAdapter implements PlatformObjectPersistencePort {

    private final PlatformObjectJpaRepository object_jpa_repository;
    private final PlatformObjectPersistenceMapper object_persistence_mapper;

    public PlatformObjectPersistenceAdapter(
            PlatformObjectJpaRepository object_jpa_repository,
            PlatformObjectPersistenceMapper object_persistence_mapper
    ) {
        this.object_jpa_repository = object_jpa_repository;
        this.object_persistence_mapper = object_persistence_mapper;
    }

    @Override
    public PlatformObject save(PlatformObject object) {
        PlatformObjectEntity entity = object_persistence_mapper.toEntity(object);
        PlatformObjectEntity saved = object_jpa_repository.save(entity);
        return object_persistence_mapper.toDomain(saved);
    }

    @Override
    public Optional<PlatformObject> findById(UUID id) {
        return object_jpa_repository.findById(id).map(object_persistence_mapper::toDomain);
    }

    @Override
    public Optional<PlatformObject> findByPlatformIdAndExternalIdentifier(UUID platform_id, UUID external_identifier) {
        return object_jpa_repository.findByPlatformIdAndExternalIdentifier(platform_id, external_identifier)
                .map(object_persistence_mapper::toDomain);
    }

    @Override
    public Optional<PlatformObject> findFirstByPlatformIdAndExternalUserId(UUID platform_id, String external_user_id) {
        return object_jpa_repository.findFirstByPlatformIdAndExternalUserId(platform_id, external_user_id)
                .map(object_persistence_mapper::toDomain);
    }

    @Override
    public List<PlatformObject> findAllByPlatformId(UUID platform_id) {
        return object_jpa_repository.findAllByPlatformId(platform_id).stream()
                .map(object_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByPlatformId(UUID platform_id) {
        return object_jpa_repository.countByPlatformId(platform_id);
    }

    @Override
    public long countByPlatformIdAndActive(UUID platform_id, boolean active) {
        return object_jpa_repository.countByPlatformIdAndActive(platform_id, active);
    }

    @Override
    public void deleteById(UUID id) {
        object_jpa_repository.deleteById(id);
    }
}
