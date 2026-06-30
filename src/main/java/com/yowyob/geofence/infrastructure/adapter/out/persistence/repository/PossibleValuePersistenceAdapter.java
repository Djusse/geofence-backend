package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PossibleValueEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.PossibleValuePersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for STRING parameter possible values.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Component
public class PossibleValuePersistenceAdapter implements PossibleValuePersistencePort {

    private final PossibleValueJpaRepository repository;
    private final PossibleValuePersistenceMapper mapper;

    public PossibleValuePersistenceAdapter(
            PossibleValueJpaRepository repository,
            PossibleValuePersistenceMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public PossibleValue save(PossibleValue value) {
        return mapper.toDomain(repository.save(mapper.toEntity(value)));
    }

    @Override
    public Optional<PossibleValue> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<PossibleValue> findAllByStringParameterId(UUID stringParameterId) {
        return repository.findAllByStringParameterIdOrderByCreatedAt(stringParameterId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<PossibleValue> findByParameterAndNormalized(UUID stringParameterId, String normalized) {
        return repository.findByStringParameterIdAndValueNormalized(stringParameterId, normalized)
                .map(mapper::toDomain);
    }

    @Override
    public long countByStringParameterId(UUID stringParameterId) {
        return repository.countByStringParameterId(stringParameterId);
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public void deleteAllByStringParameterId(UUID stringParameterId) {
        repository.deleteAllByStringParameterId(stringParameterId);
    }
}
