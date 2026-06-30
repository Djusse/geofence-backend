package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * DTO for purchasing or renewing a subscription.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record SubscribeUserRequest(
        @JsonProperty("name") String name,
        @JsonProperty("price_per_month") BigDecimal pricePerMonth,
        @JsonProperty("duration_days") Integer durationDays,
        @JsonProperty("max_objects") Integer maxObjects,
        @JsonProperty("max_objects_per_platform") Integer maxObjectsPerPlatform,
        @JsonProperty("max_parameters_per_object") Integer maxParametersPerObject
) {}
