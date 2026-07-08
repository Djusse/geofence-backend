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
 * Input port for managing NUMERIC parameter rules. The three rule kinds are mutually exclusive.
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
