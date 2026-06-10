package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ParameterEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.ParameterPersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter for object parameters.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class ParameterPersistenceAdapter implements ParameterPersistencePort {

    private final ParameterJpaRepository parameter_jpa_repository;
    private final ParameterPersistenceMapper parameter_persistence_mapper;

    public ParameterPersistenceAdapter(
            ParameterJpaRepository parameter_jpa_repository,
            ParameterPersistenceMapper parameter_persistence_mapper
    ) {
        this.parameter_jpa_repository = parameter_jpa_repository;
        this.parameter_persistence_mapper = parameter_persistence_mapper;
    }

    @Override
    public ObjectParameter save(ObjectParameter parameter) {
        ParameterEntity entity = parameter_persistence_mapper.toEntity(parameter);
        ParameterEntity saved = parameter_jpa_repository.save(entity);
        return parameter_persistence_mapper.toDomain(saved);
    }

    @Override
    public Optional<ObjectParameter> findById(UUID id) {
        return parameter_jpa_repository.findById(id).map(parameter_persistence_mapper::toDomain);
    }

    @Override
    public List<ObjectParameter> findAllByObjectId(UUID object_id) {
        return parameter_jpa_repository.findAllByObjectId(object_id).stream()
                .map(parameter_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<ObjectParameter> findAllByObjectIdAndType(UUID object_id, ParameterType parameter_type) {
        return parameter_jpa_repository.findAllByObjectIdAndParameterType(object_id, parameter_type).stream()
                .map(parameter_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByObjectId(UUID object_id) {
        return parameter_jpa_repository.countByObjectId(object_id);
    }

    @Override
    public long countByObjectIdAndType(UUID object_id, ParameterType parameter_type) {
        return parameter_jpa_repository.countByObjectIdAndParameterType(object_id, parameter_type);
    }

    @Override
    public void deleteById(UUID id) {
        parameter_jpa_repository.deleteById(id);
    }
}
