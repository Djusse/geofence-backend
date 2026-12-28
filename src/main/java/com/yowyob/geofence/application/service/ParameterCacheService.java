package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.port.out.ParameterCachePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Cache-aside access to object parameters.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class ParameterCacheService {

    private final ParameterCachePort cache;
    private final ParameterPersistencePort parameters;

    public ParameterCacheService(
            ParameterCachePort cache,
            ParameterPersistencePort parameters
    ) {
        this.cache = cache;
        this.parameters = parameters;
    }

    public List<ObjectParameter> getParametersForObject(UUID objectId) {
        return cache.getObjectParameters(objectId)
                .orElseGet(() -> {
                    List<ObjectParameter> loaded = parameters.findAllByObjectId(objectId);
                    cache.putObjectParameters(objectId, loaded);
                    return loaded;
                });
    }

    public void refreshObjectParameters(UUID objectId) {
        cache.putObjectParameters(objectId, parameters.findAllByObjectId(objectId));
    }

    public void evictObjectParameters(UUID objectId) {
        cache.evictObjectParameters(objectId);
    }

    public void updateCachedParameter(UUID objectId, ObjectParameter updated) {
        cache.getObjectParameters(objectId).ifPresent(existing -> {
            List<ObjectParameter> copy = new ArrayList<>(existing);
            for (int i = 0; i < copy.size(); i++) {
                if (copy.get(i).id().equals(updated.id())) {
                    copy.set(i, updated);
                    cache.putObjectParameters(objectId, copy);
                    return;
                }
            }
        });
    }
}
