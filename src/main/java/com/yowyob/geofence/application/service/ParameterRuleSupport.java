package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.ParameterNotFoundException;
import com.yowyob.geofence.domain.exception.ParameterTypeMismatchException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Shared scope/type validation for parameter rule services.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Component
public class ParameterRuleSupport {

    private final PlatformObjectPersistencePort object_persistence_port;
    private final ParameterPersistencePort parameter_persistence_port;

    public ParameterRuleSupport(
            PlatformObjectPersistencePort object_persistence_port,
            ParameterPersistencePort parameter_persistence_port
    ) {
        this.object_persistence_port = object_persistence_port;
        this.parameter_persistence_port = parameter_persistence_port;
    }

    /** Verifies parameter exists, belongs to the object/platform, and matches the expected type. */
    public ObjectParameter requireParameterOfType(
            UUID platformId,
            UUID objectId,
            UUID parameterId,
            ParameterType expectedType
    ) {
        ObjectParameter parameter = parameter_persistence_port.findById(parameterId)
                .orElseThrow(() -> new ParameterNotFoundException("Parameter not found: " + parameterId));
        if (!parameter.object_id().equals(objectId)) {
            throw new ParameterNotFoundException(
                    "Parameter " + parameterId + " does not belong to object " + objectId
            );
        }
        requireObjectOnPlatform(platformId, objectId);
        if (parameter.parameter_type() != expectedType) {
            throw new ParameterTypeMismatchException(
                    "Parameter " + parameterId + " is of type " + parameter.parameter_type()
                            + " but " + expectedType + " was expected"
            );
        }
        return parameter;
    }

    /** Same as {@link #requireParameterOfType} but also enforces the owning object is active. */
    public ObjectParameter requireActiveParameterOfType(
            UUID platformId,
            UUID objectId,
            UUID parameterId,
            ParameterType expectedType
    ) {
        PlatformObject object = requireObjectOnPlatform(platformId, objectId);
        ObjectParameter parameter = requireParameterOfType(platformId, objectId, parameterId, expectedType);
        if (!object.isActive()) {
            throw new InactivePlatformObjectException("Object is inactive: " + objectId);
        }
        return parameter;
    }

    private PlatformObject requireObjectOnPlatform(UUID platformId, UUID objectId) {
        PlatformObject object = object_persistence_port.findById(objectId)
                .orElseThrow(() -> new PlatformObjectNotFoundException("Object not found: " + objectId));
        if (!object.platform_id().equals(platformId)) {
            throw new PlatformObjectNotFoundException(
                    "Object " + objectId + " does not belong to platform " + platformId
            );
        }
        return object;
    }
}
