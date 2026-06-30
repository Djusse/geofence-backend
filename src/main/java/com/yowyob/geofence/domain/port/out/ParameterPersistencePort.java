package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for object parameter persistence operations.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface ParameterPersistencePort {
    ObjectParameter save(ObjectParameter parameter);
    Optional<ObjectParameter> findById(UUID id);
    List<ObjectParameter> findAllByObjectId(UUID object_id);
    List<ObjectParameter> findAllByObjectIdAndType(UUID object_id, ParameterType parameter_type);
    long countByObjectId(UUID object_id);
    long countByObjectIdAndType(UUID object_id, ParameterType parameter_type);
    void deleteById(UUID id);
}
