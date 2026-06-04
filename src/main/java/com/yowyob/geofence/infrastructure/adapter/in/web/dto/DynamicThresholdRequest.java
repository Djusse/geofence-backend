package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

/**
 * Request payload for configuring a dynamic threshold rule (with its time slots).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record DynamicThresholdRequest(
        @NotEmpty(message = "at least one time slot is required")
        @Valid
        @JsonProperty("time_slots")
        List<Slot> timeSlots
) {
    public record Slot(
            @NotNull(message = "start_time is required")
            @JsonFormat(pattern = "HH:mm")
            @JsonProperty("start_time") LocalTime startTime,

            @NotNull(message = "end_time is required")
            @JsonFormat(pattern = "HH:mm")
            @JsonProperty("end_time") LocalTime endTime,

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
}
