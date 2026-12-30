package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.UUID;

/**
 * Simplified parameter summary nested under {@link ObjetSurveilleV1}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ParametreV1(
        UUID id,
        String nom,
        String type,
        @JsonInclude(JsonInclude.Include.NON_NULL) String unite,
        @JsonInclude(JsonInclude.Include.NON_NULL) String capteurMobileId,
        String derniereValeur,
        Instant updatedAt
) {
}
