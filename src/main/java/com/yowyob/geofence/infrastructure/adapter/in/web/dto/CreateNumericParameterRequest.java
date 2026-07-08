package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Request payload for creating a numeric parameter (storage precision is mandatory).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record CreateNumericParameterRequest(
        @NotBlank(message = "Parameter name cannot be blank")
        @JsonProperty("name")
        String name,

        @NotBlank(message = "Last value cannot be blank")
        @JsonProperty("last_value")
        String lastValue,

        @NotNull(message = "Storage precision is required")
        @DecimalMin(value = "0.000001", message = "Storage precision must be positive")
        @JsonProperty("storage_precision")
        BigDecimal storagePrecision
) {}
