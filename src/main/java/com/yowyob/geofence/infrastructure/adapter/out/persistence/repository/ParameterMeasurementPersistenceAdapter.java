package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.ParameterMeasurementPersistenceMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for the measurement time series.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class ParameterMeasurementPersistenceAdapter implements ParameterMeasurementPersistencePort {

    private final ParameterMeasurementJpaRepository repository;
    private final ParameterMeasurementPersistenceMapper mapper;

    public ParameterMeasurementPersistenceAdapter(
            ParameterMeasurementJpaRepository repository,
            ParameterMeasurementPersistenceMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public ParameterMeasurement save(ParameterMeasurement measurement) {
        return mapper.toDomain(repository.save(mapper.toEntity(measurement)));
    }

    @Override
    @Transactional
    public ParameterMeasurement incrementOccurrence(UUID measurementId, Instant recordedAt) {
        var entity = repository.findById(measurementId)
                .orElseThrow(() -> new IllegalStateException("Measurement not found: " + measurementId));
        entity.setOccurrenceCount(entity.getOccurrenceCount() + 1);
        if (recordedAt != null) {
            entity.setRecordedAt(recordedAt);
        }
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public Optional<ParameterMeasurement> findLatestByParameterId(UUID parameterId) {
        return repository.findByParameterIdOrderByRecordedAtDesc(parameterId, PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .map(mapper::toDomain);
    }

    @Override
    public Optional<Instant> findLatestDate(UUID objectId) {
        return Optional.ofNullable(repository.findLatestDate(objectId));
    }

    @Override
    public Map<UUID, Instant> findLatestDateByObject(UUID platformId) {
        Map<UUID, Instant> dates = new HashMap<>();
        for (Object[] row : repository.findLatestDateByObject(platformId)) {
            if (row[1] != null) {
                dates.merge((UUID) row[0], (Instant) row[1], (a, b) -> a.isAfter(b) ? a : b);
            }
        }
        return dates;
    }

    @Override
    public List<ParameterMeasurement> findByParameterIdSince(UUID parameterId, Instant since) {
        return repository.findSince(parameterId, since).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<ParameterMeasurement> findByParameterIdBetween(UUID parameterId, Instant from, Instant to) {
        return repository.findBetween(parameterId, from, to).stream().map(mapper::toDomain).toList();
    }

    @Override
    public long sumOccurrenceCountBetween(Instant from, Instant to) {
        return repository.sumOccurrenceCountBetween(from, to);
    }

    @Override
    public long sumOccurrenceCountByPlatformIdBetween(UUID platformId, Instant from, Instant to) {
        return repository.sumOccurrenceCountByPlatformIdBetween(platformId, from, to);
    }

    @Override
    @Transactional
    public void deleteAllByParameterId(UUID parameterId) {
        repository.deleteAllByParameterId(parameterId);
    }
}
