package com.yowyob.geofence.domain.port.in;

import java.util.List;
import java.util.UUID;

public interface InstantiateTemplateUseCase {
    InstantiationResult instantiate(
            UUID platformId,
            UUID templateId,
            String objectName,
            String externalUserId,
            List<ParameterInstantiationInput> parameters
    );
}
