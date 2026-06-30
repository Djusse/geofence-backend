package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.RuleTypeConflictException;
import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.NumericRuleConfiguration;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TimeSlot;
import com.yowyob.geofence.domain.model.TrendRule;
import com.yowyob.geofence.domain.model.TrendType;
import com.yowyob.geofence.domain.port.in.ManageNumericParameterRulesUseCase;
import com.yowyob.geofence.domain.port.out.NumericRulePersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Application service managing NUMERIC parameter rules with exclusivity enforcement.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Service
@Transactional
public class NumericParameterRuleService implements ManageNumericParameterRulesUseCase {

    private final ParameterRuleSupport support;
    private final NumericRulePersistencePort persistence;

    public NumericParameterRuleService(
            ParameterRuleSupport support,
            NumericRulePersistencePort persistence
    ) {
        this.support = support;
        this.persistence = persistence;
    }

    @Override
    @Transactional(readOnly = true)
    public NumericRuleConfiguration getRules(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
        return new NumericRuleConfiguration(
                persistence.findSimpleByParameterId(parameterId).orElse(null),
                persistence.findDynamicByParameterId(parameterId).orElse(null),
                persistence.findTrendByParameterId(parameterId).orElse(null)
        );
    }

    @Override
    public SimpleThresholdRule setSimpleThreshold(
            UUID platformId, UUID objectId, UUID parameterId,
            BigDecimal minThreshold, BigDecimal maxThreshold, boolean alertIfBelow, boolean alertIfAbove
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
        rejectIfOtherKind(parameterId, NumericRuleKind.SIMPLE);
        persistence.deleteSimpleByParameterId(parameterId);
        SimpleThresholdRule rule = SimpleThresholdRule.create(
                parameterId, minThreshold, maxThreshold, alertIfBelow, alertIfAbove
        );
        return persistence.saveSimple(rule);
    }

    @Override
    public DynamicThresholdRule setDynamicThreshold(
            UUID platformId, UUID objectId, UUID parameterId, List<TimeSlotInput> slots
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
        rejectIfOtherKind(parameterId, NumericRuleKind.DYNAMIC);
        List<TimeSlot> domainSlots = (slots == null ? List.<TimeSlotInput>of() : slots).stream()
                .map(s -> TimeSlot.create(
                        s.startTime(), s.endTime(), s.minThreshold(), s.maxThreshold(),
                        s.alertIfBelow(), s.alertIfAbove()
                ))
                .toList();
        DynamicThresholdRule rule = DynamicThresholdRule.create(parameterId, domainSlots);
        persistence.deleteDynamicByParameterId(parameterId);
        return persistence.saveDynamic(rule);
    }

    @Override
    public TrendRule setTrend(
            UUID platformId, UUID objectId, UUID parameterId,
            TrendType trendType, BigDecimal percentage, int durationMinutes
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
        rejectIfOtherKind(parameterId, NumericRuleKind.TREND);
        persistence.deleteTrendByParameterId(parameterId);
        TrendRule rule = TrendRule.create(parameterId, trendType, percentage, durationMinutes);
        return persistence.saveTrend(rule);
    }

    @Override
    public void clearRules(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
        persistence.deleteSimpleByParameterId(parameterId);
        persistence.deleteDynamicByParameterId(parameterId);
        persistence.deleteTrendByParameterId(parameterId);
    }

    /** Ensures only one rule kind exists; the incoming kind may replace itself but not coexist with others. */
    private void rejectIfOtherKind(UUID parameterId, NumericRuleKind incoming) {
        if (incoming != NumericRuleKind.SIMPLE && persistence.findSimpleByParameterId(parameterId).isPresent()) {
            throw conflict("simple threshold");
        }
        if (incoming != NumericRuleKind.DYNAMIC && persistence.findDynamicByParameterId(parameterId).isPresent()) {
            throw conflict("dynamic threshold");
        }
        if (incoming != NumericRuleKind.TREND && persistence.findTrendByParameterId(parameterId).isPresent()) {
            throw conflict("trend");
        }
    }

    private RuleTypeConflictException conflict(String existing) {
        return new RuleTypeConflictException(
                "Numeric parameter already has a " + existing + " rule. Clear it before configuring another kind."
        );
    }

    private enum NumericRuleKind {
        SIMPLE, DYNAMIC, TREND
    }
}
