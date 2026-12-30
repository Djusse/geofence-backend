package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.NumericRuleConfiguration;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TrendType;
import com.yowyob.geofence.domain.model.TrendRule;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Input port for managing NUMERIC parameter rules.
 *
 * <p>The three rule kinds live in dedicated tables and can coexist on the same parameter
 * (e.g. a simple threshold combined with a trend detector).</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public interface ManageNumericParameterRulesUseCase {

    NumericRuleConfiguration getRules(UUID platformId, UUID objectId, UUID parameterId);

    SimpleThresholdRule setSimpleThreshold(
            UUID platformId, UUID objectId, UUID parameterId,
            BigDecimal minThreshold, BigDecimal maxThreshold, boolean alertIfBelow, boolean alertIfAbove
    );

    DynamicThresholdRule setDynamicThreshold(
            UUID platformId, UUID objectId, UUID parameterId, List<TimeSlotInput> slots
    );

    TrendRule setTrend(
            UUID platformId, UUID objectId, UUID parameterId,
            TrendType trendType, BigDecimal percentage, int durationMinutes
    );

    /** Removes only the simple threshold rule, leaving dynamic/trend rules untouched. */
    void clearSimpleThreshold(UUID platformId, UUID objectId, UUID parameterId);

    void clearDynamicThreshold(UUID platformId, UUID objectId, UUID parameterId);

    void clearTrend(UUID platformId, UUID objectId, UUID parameterId);

    void clearRules(UUID platformId, UUID objectId, UUID parameterId);

    /** Carrier for an incoming time slot definition. */
    record TimeSlotInput(
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal minThreshold,
            BigDecimal maxThreshold,
            boolean alertIfBelow,
            boolean alertIfAbove
    ) {}
}
