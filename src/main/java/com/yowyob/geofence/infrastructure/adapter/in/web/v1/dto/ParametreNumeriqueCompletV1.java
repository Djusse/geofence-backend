package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Complete V1 DTO for a numeric parameter, including all alert rules.
 * Used for GET /v1/objets/{id}/parametres/{id} when parameter type is NUMERIC.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ParametreNumeriqueCompletV1(
        UUID id,
        String nom,
        String type,            // Always "NUMERIC"
        String unite,
        String capteurMobileId,
        List<Object> regles,    // List of SeuilSimpleV1 | SeuilDynamiqueV1 | RegleTendanceV1
        String description,
        boolean estActif,
        String derniereValeur,
        Instant createdAt,
        Instant updatedAt
) {
}
