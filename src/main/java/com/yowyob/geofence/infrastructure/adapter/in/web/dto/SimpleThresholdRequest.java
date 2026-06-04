package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Request payload for configuring a simple threshold rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record SimpleThresholdRequest(
        @JsonProperty("min_threshold") BigDecimal minThreshold,
        @JsonProperty("max_threshold") BigDecimal maxThreshold,
        @JsonProperty("alert_if_below") Boolean alertIfBelow,
        @JsonProperty("alert_if_above") Boolean alertIfAbove
) {
    public boolean alertIfBelowOrFalse() {
        return alertIfBelow != null && alertIfBelow;
    }

    public boolean alertIfAboveOrFalse() {
        return alertIfAbove != null && alertIfAbove;
    }
}
