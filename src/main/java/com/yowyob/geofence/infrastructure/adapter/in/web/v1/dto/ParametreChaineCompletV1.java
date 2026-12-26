package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

/**
 * Complete V1 DTO for a string parameter, including allowed/triggering values.
 * Used for GET /v1/objets/{id}/parametres/{id} when parameter type is STRING.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ParametreChaineCompletV1(
        UUID id,
        String nom,
        String type,                       // Always "STRING"
        ConfigurationChaineV1 configuration,
        String unite,
        String capteurMobileId,
        String description,
        boolean estActif,
        String derniereValeur,
        Instant createdAt,
        Instant updatedAt
) {
}
