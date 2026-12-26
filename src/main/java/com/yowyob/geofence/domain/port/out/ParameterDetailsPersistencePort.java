package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ParameterDetails;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Unit and phone sensor of the parameters. */
public interface ParameterDetailsPersistencePort {

    void save(UUID parameterId, ParameterDetails details);

    /** Parameters without any detail are absent from the result. */
    Map<UUID, ParameterDetails> findAll(Collection<UUID> parameterIds);

    default ParameterDetails find(UUID parameterId) {
        return findAll(java.util.List.of(parameterId)).getOrDefault(parameterId, ParameterDetails.NONE);
    }
}
