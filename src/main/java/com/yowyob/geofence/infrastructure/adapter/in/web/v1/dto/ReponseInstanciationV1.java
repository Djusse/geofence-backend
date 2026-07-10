package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.Map;
import java.util.UUID;

public record ReponseInstanciationV1(
        UUID objetId,
        DispositifV1 dispositif,
        Map<String, Object> configurationMobile
) {
    public record DispositifV1(
            String cleAPI,
            String lienEnvoi
    ) {}
}
