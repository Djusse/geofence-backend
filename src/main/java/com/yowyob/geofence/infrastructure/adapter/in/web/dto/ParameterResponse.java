package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;

import java.math.BigDecimal;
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

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonProperty("storage_precision")
        BigDecimal storagePrecision,

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("updated_at")
        Instant updatedAt
) {
    public static ParameterResponse fromDomain(ObjectParameter parameter) {
        BigDecimal precision = parameter instanceof NumericParameter numeric
                ? numeric.storagePrecision()
                : null;
        return new ParameterResponse(
                parameter.id(),
                parameter.object_id(),
                parameter.name(),
                parameter.last_value(),
                parameter.parameter_type(),
                precision,
                parameter.created_at(),
                parameter.updated_at()
        );
    }
}
