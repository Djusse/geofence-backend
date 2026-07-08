package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.TrendType;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Request payload for configuring a trend rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record TrendRequest(
        @NotNull(message = "trend_type is required")
        @JsonProperty("trend_type") TrendType trendType,

        @NotNull(message = "percentage is required")
        @JsonProperty("percentage") BigDecimal percentage,

        @NotNull(message = "duration_minutes is required")
        @JsonProperty("duration_minutes") Integer durationMinutes
) {}
