package com.yowyob.geofence.application.service;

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
 * Application service managing NUMERIC parameter rules.
 *
 * <p>Rule kinds (simple threshold, dynamic threshold, trend) are stored in separate tables and
 * may coexist on the same parameter: a single SEUIL_SIMPLE + TENDANCE configuration is valid and
 * must be persisted entirely.</p>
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
    public void clearSimpleThreshold(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
        persistence.deleteSimpleByParameterId(parameterId);
    }

    @Override
    public void clearDynamicThreshold(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
        persistence.deleteDynamicByParameterId(parameterId);
    }

    @Override
    public void clearTrend(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
        persistence.deleteTrendByParameterId(parameterId);
    }

    @Override
    public TrendRule setTrend(
            UUID platformId, UUID objectId, UUID parameterId,
            TrendType trendType, BigDecimal percentage, int durationMinutes
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.NUMERIC);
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
}
