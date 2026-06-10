package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.ParameterNotFoundException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service for object parameter management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Service
public class ParameterService implements ManageParameterUseCase {

    private final PlatformObjectPersistencePort object_persistence_port;
    private final ParameterPersistencePort parameter_persistence_port;
    private final ParameterCacheService parameter_cache_service;

    public ParameterService(
            PlatformObjectPersistencePort object_persistence_port,
            ParameterPersistencePort parameter_persistence_port,
            ParameterCacheService parameter_cache_service
    ) {
        this.object_persistence_port = object_persistence_port;
        this.parameter_persistence_port = parameter_persistence_port;
        this.parameter_cache_service = parameter_cache_service;
    }

    @Override
    public ObjectParameter createNumericParameter(
            UUID platform_id,
            UUID object_id,
            String name,
            String last_value,
            BigDecimal storage_precision
    ) {
        requireActiveObjectOnPlatform(platform_id, object_id);
        NumericParameter parameter = NumericParameter.create(object_id, name, last_value, storage_precision);
        ObjectParameter saved = parameter_persistence_port.save(parameter);
        parameter_cache_service.refreshObjectParameters(object_id);
        return saved;
    }

    @Override
    public ObjectParameter createStringParameter(
            UUID platform_id,
            UUID object_id,
            String name,
            String last_value
    ) {
        requireActiveObjectOnPlatform(platform_id, object_id);
        StringParameter parameter = StringParameter.create(object_id, name, last_value);
        ObjectParameter saved = parameter_persistence_port.save(parameter);
        parameter_cache_service.refreshObjectParameters(object_id);
        return saved;
    }

    @Override
    public ObjectParameter createGeospatialParameter(
            UUID platform_id,
            UUID object_id,
            String name,
            String last_value
    ) {
        requireActiveObjectOnPlatform(platform_id, object_id);
        GeospatialParameter parameter = GeospatialParameter.create(object_id, name, last_value);
        ObjectParameter saved = parameter_persistence_port.save(parameter);
        parameter_cache_service.refreshObjectParameters(object_id);
        return saved;
    }

    @Override
    public ObjectParameter updateParameterName(
            UUID platform_id,
            UUID object_id,
            UUID parameter_id,
            String name
    ) {
        ObjectParameter parameter = requireParameterOnObject(platform_id, object_id, parameter_id);
        parameter.updateName(name);
        ObjectParameter saved = parameter_persistence_port.save(parameter);
        parameter_cache_service.refreshObjectParameters(object_id);
        return saved;
    }

    @Override
    public ObjectParameter updateParameterValue(
            UUID platform_id,
            UUID object_id,
            UUID parameter_id,
            String last_value
    ) {
        ObjectParameter parameter = requireParameterOnObject(platform_id, object_id, parameter_id);
        parameter.updateLastValue(last_value);
        ObjectParameter saved = parameter_persistence_port.save(parameter);
        parameter_cache_service.refreshObjectParameters(object_id);
        return saved;
    }

    @Override
    public Optional<ObjectParameter> getParameter(UUID platform_id, UUID object_id, UUID parameter_id) {
        return parameter_persistence_port.findById(parameter_id)
                .filter(param -> param.object_id().equals(object_id))
                .filter(param -> objectBelongsToPlatform(platform_id, object_id));
    }

    @Override
    public List<ObjectParameter> listParameters(UUID platform_id, UUID object_id, ParameterType parameter_type) {
        requireObjectOnPlatform(platform_id, object_id);
        if (parameter_type == null) {
            return parameter_persistence_port.findAllByObjectId(object_id);
        }
        return parameter_persistence_port.findAllByObjectIdAndType(object_id, parameter_type);
    }

    @Override
    public void deleteParameter(UUID platform_id, UUID object_id, UUID parameter_id) {
        requireParameterOnObject(platform_id, object_id, parameter_id);
        parameter_persistence_port.deleteById(parameter_id);
        parameter_cache_service.refreshObjectParameters(object_id);
    }

    private PlatformObject requireObjectOnPlatform(UUID platform_id, UUID object_id) {
        PlatformObject object = object_persistence_port.findById(object_id)
                .orElseThrow(() -> new PlatformObjectNotFoundException("Object not found: " + object_id));
        if (!object.platform_id().equals(platform_id)) {
            throw new PlatformObjectNotFoundException(
                    "Object " + object_id + " does not belong to platform " + platform_id
            );
        }
        return object;
    }

    private PlatformObject requireActiveObjectOnPlatform(UUID platform_id, UUID object_id) {
        PlatformObject object = requireObjectOnPlatform(platform_id, object_id);
        if (!object.isActive()) {
            throw new InactivePlatformObjectException("Object is inactive: " + object_id);
        }
        return object;
    }

    private ObjectParameter requireParameterOnObject(UUID platform_id, UUID object_id, UUID parameter_id) {
        ObjectParameter parameter = parameter_persistence_port.findById(parameter_id)
                .orElseThrow(() -> new ParameterNotFoundException("Parameter not found: " + parameter_id));
        if (!parameter.object_id().equals(object_id)) {
            throw new ParameterNotFoundException(
                    "Parameter " + parameter_id + " does not belong to object " + object_id
            );
        }
        requireObjectOnPlatform(platform_id, object_id);
        return parameter;
    }

    private boolean objectBelongsToPlatform(UUID platform_id, UUID object_id) {
        return object_persistence_port.findById(object_id)
                .map(obj -> obj.platform_id().equals(platform_id))
                .orElse(false);
    }
}
