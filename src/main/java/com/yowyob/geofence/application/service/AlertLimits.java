package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TimeSlot;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Limits below / above which a numeric parameter raises an alert. The mobile app
 * simulates values around them instead of drawing meaningless numbers.
 *
 * <p>With time slots, the widest bounds are kept: the phone does not know the slots.</p>
 */
public record AlertLimits(BigDecimal min, BigDecimal max) {

    public static final AlertLimits NONE = new AlertLimits(null, null);

    public static AlertLimits of(SimpleThresholdRule simple, DynamicThresholdRule dynamic) {
        List<TimeSlot> slots = dynamic == null ? List.of() : dynamic.timeSlots();
        BigDecimal min = Stream.concat(
                Stream.ofNullable(simple).filter(SimpleThresholdRule::alertIfBelow).map(SimpleThresholdRule::minThreshold),
                slots.stream().filter(TimeSlot::alertIfBelow).map(TimeSlot::minThreshold)
        ).filter(Objects::nonNull).min(Comparator.naturalOrder()).orElse(null);
        BigDecimal max = Stream.concat(
                Stream.ofNullable(simple).filter(SimpleThresholdRule::alertIfAbove).map(SimpleThresholdRule::maxThreshold),
                slots.stream().filter(TimeSlot::alertIfAbove).map(TimeSlot::maxThreshold)
        ).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
        return new AlertLimits(min, max);
    }

    /** JSON form, empty when nothing is limited. */
    Map<String, Object> toJson() {
        Map<String, Object> json = new LinkedHashMap<>();
        if (min != null) {
            json.put("min", min);
        }
        if (max != null) {
            json.put("max", max);
        }
        return json;
    }
}
