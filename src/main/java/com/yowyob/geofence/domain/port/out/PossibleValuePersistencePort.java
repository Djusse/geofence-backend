package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.PossibleValue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for persisting STRING parameter possible values.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public interface PossibleValuePersistencePort {
    PossibleValue save(PossibleValue value);
    Optional<PossibleValue> findById(UUID id);
    List<PossibleValue> findAllByStringParameterId(UUID stringParameterId);
    Optional<PossibleValue> findByParameterAndNormalized(UUID stringParameterId, String normalized);
    long countByStringParameterId(UUID stringParameterId);
    void deleteById(UUID id);
    void deleteAllByStringParameterId(UUID stringParameterId);
}
