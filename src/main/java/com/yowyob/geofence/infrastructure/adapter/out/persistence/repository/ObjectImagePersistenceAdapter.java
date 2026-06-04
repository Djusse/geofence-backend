package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.ObjectImage;
import com.yowyob.geofence.domain.port.out.ObjectImagePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.ObjectImagePersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for object image metadata.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class ObjectImagePersistenceAdapter implements ObjectImagePersistencePort {

    private final ObjectImageJpaRepository repository;
    private final ObjectImagePersistenceMapper mapper;

    public ObjectImagePersistenceAdapter(
            ObjectImageJpaRepository repository,
            ObjectImagePersistenceMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public ObjectImage save(ObjectImage image) {
        return mapper.toDomain(repository.save(mapper.toEntity(image)));
    }

    @Override
    public Optional<ObjectImage> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<ObjectImage> findAllByObjectId(UUID objectId) {
        return repository.findByObjectIdOrderByPositionAsc(objectId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public long countByObjectId(UUID objectId) {
        return repository.countByObjectId(objectId);
    }

    @Override
    public int maxPositionByObjectId(UUID objectId) {
        return repository.maxPositionByObjectId(objectId);
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public void deleteAllByObjectId(UUID objectId) {
        repository.deleteByObjectId(objectId);
    }
}
