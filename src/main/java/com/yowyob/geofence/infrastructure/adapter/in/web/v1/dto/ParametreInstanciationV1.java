package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.Map;

public record ParametreInstanciationV1(
        String typeParametreId,
        String nom,
        String type,
        Map<String, Object> configuration,
        java.util.List<Map<String, Object>> regles
) {
}
