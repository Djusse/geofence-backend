package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;

import java.time.Instant;
import java.util.UUID;

/**
 * Response payload for an object parameter.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record ParameterResponse(
        @JsonProperty("id")
        UUID id,

        @JsonProperty("object_id")
        UUID objectId,

        @JsonProperty("name")
        String name,

        @JsonProperty("last_value")
        String lastValue,

        @JsonProperty("parameter_type")
        ParameterType parameterType,

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("updated_at")
        Instant updatedAt
) {
    public static ParameterResponse fromDomain(ObjectParameter parameter) {
        return new ParameterResponse(
                parameter.id(),
                parameter.object_id(),
                parameter.name(),
                parameter.last_value(),
                parameter.parameter_type(),
                parameter.created_at(),
                parameter.updated_at()
        );
    }
}
