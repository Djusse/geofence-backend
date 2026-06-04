package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.NumericRuleConfiguration;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TrendRule;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Aggregated response describing the numeric rule configured on a parameter.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NumericRuleResponse(
        @JsonProperty("rule_type") String ruleType,
        @JsonProperty("simple_threshold") Simple simpleThreshold,
        @JsonProperty("dynamic_threshold") Dynamic dynamicThreshold,
        @JsonProperty("trend") Trend trend
) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Simple(
            @JsonProperty("id") UUID id,
            @JsonProperty("min_threshold") BigDecimal minThreshold,
            @JsonProperty("max_threshold") BigDecimal maxThreshold,
            @JsonProperty("alert_if_below") boolean alertIfBelow,
            @JsonProperty("alert_if_above") boolean alertIfAbove
    ) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Dynamic(
            @JsonProperty("id") UUID id,
            @JsonProperty("time_slots") List<Slot> timeSlots
    ) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Slot(
            @JsonProperty("id") UUID id,
            @JsonFormat(pattern = "HH:mm") @JsonProperty("start_time") LocalTime startTime,
            @JsonFormat(pattern = "HH:mm") @JsonProperty("end_time") LocalTime endTime,
            @JsonProperty("min_threshold") BigDecimal minThreshold,
            @JsonProperty("max_threshold") BigDecimal maxThreshold,
            @JsonProperty("alert_if_below") boolean alertIfBelow,
            @JsonProperty("alert_if_above") boolean alertIfAbove
    ) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Trend(
            @JsonProperty("id") UUID id,
            @JsonProperty("trend_type") String trendType,
            @JsonProperty("percentage") BigDecimal percentage,
            @JsonProperty("duration_minutes") int durationMinutes
    ) {}

    public static Simple fromSimple(SimpleThresholdRule r) {
        return new Simple(r.id(), r.minThreshold(), r.maxThreshold(), r.alertIfBelow(), r.alertIfAbove());
    }

    public static Dynamic fromDynamic(DynamicThresholdRule r) {
        List<Slot> slots = r.timeSlots().stream()
                .map(s -> new Slot(
                        s.id(), s.startTime(), s.endTime(),
                        s.minThreshold(), s.maxThreshold(), s.alertIfBelow(), s.alertIfAbove()
                ))
                .toList();
        return new Dynamic(r.id(), slots);
    }

    public static Trend fromTrend(TrendRule r) {
        return new Trend(r.id(), r.trendType().name(), r.percentage(), r.durationMinutes());
    }

    public static NumericRuleResponse fromConfiguration(NumericRuleConfiguration config) {
        if (config.simpleThreshold() != null) {
            return new NumericRuleResponse("SIMPLE", fromSimple(config.simpleThreshold()), null, null);
        }
        if (config.dynamicThreshold() != null) {
            return new NumericRuleResponse("DYNAMIC", null, fromDynamic(config.dynamicThreshold()), null);
        }
        if (config.trend() != null) {
            return new NumericRuleResponse("TREND", null, null, fromTrend(config.trend()));
        }
        return new NumericRuleResponse("NONE", null, null, null);
    }
}
