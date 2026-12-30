package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

/**
 * Complete V1 DTO for a geospatial parameter, including all zone/route configurations.
 * Used for GET /v1/objets/{id}/parametres/{id} when parameter type is GEOSPATIAL.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ParametreGeospatialCompletV1(
        UUID id,
        String nom,
        String type,                          // Always "GEOSPATIAL"
        ConfigurationGeospatialV1 configuration,
        String unite,
        String capteurMobileId,
        String description,
        boolean estActif,
        String derniereValeur,
        Instant createdAt,
        Instant updatedAt
) {
}
