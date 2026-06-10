package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Input port for object parameter management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface ManageParameterUseCase {
    ObjectParameter createNumericParameter(
            UUID platform_id, UUID object_id, String name, String last_value, BigDecimal storage_precision
    );
    ObjectParameter createStringParameter(UUID platform_id, UUID object_id, String name, String last_value);
    ObjectParameter createGeospatialParameter(UUID platform_id, UUID object_id, String name, String last_value);
    ObjectParameter updateParameterName(UUID platform_id, UUID object_id, UUID parameter_id, String name);
    ObjectParameter updateParameterValue(UUID platform_id, UUID object_id, UUID parameter_id, String last_value);
    Optional<ObjectParameter> getParameter(UUID platform_id, UUID object_id, UUID parameter_id);
    List<ObjectParameter> listParameters(UUID platform_id, UUID object_id, ParameterType parameter_type);
    void deleteParameter(UUID platform_id, UUID object_id, UUID parameter_id);
}
