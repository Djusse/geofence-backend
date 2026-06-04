package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TrendRule;
import com.yowyob.geofence.domain.port.out.NumericRulePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.NumericRulePersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for NUMERIC parameter rules.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Component
public class NumericRulePersistenceAdapter implements NumericRulePersistencePort {

    private final SimpleThresholdRuleJpaRepository simpleRepo;
    private final DynamicThresholdRuleJpaRepository dynamicRepo;
    private final TrendRuleJpaRepository trendRepo;
    private final NumericRulePersistenceMapper mapper;

    public NumericRulePersistenceAdapter(
            SimpleThresholdRuleJpaRepository simpleRepo,
            DynamicThresholdRuleJpaRepository dynamicRepo,
            TrendRuleJpaRepository trendRepo,
            NumericRulePersistenceMapper mapper
    ) {
        this.simpleRepo = simpleRepo;
        this.dynamicRepo = dynamicRepo;
        this.trendRepo = trendRepo;
        this.mapper = mapper;
    }

    @Override
    public SimpleThresholdRule saveSimple(SimpleThresholdRule rule) {
        return mapper.toDomain(simpleRepo.save(mapper.toEntity(rule)));
    }

    @Override
    public DynamicThresholdRule saveDynamic(DynamicThresholdRule rule) {
        return mapper.toDomain(dynamicRepo.save(mapper.toEntity(rule)));
    }

    @Override
    public TrendRule saveTrend(TrendRule rule) {
        return mapper.toDomain(trendRepo.save(mapper.toEntity(rule)));
    }

    @Override
    public Optional<SimpleThresholdRule> findSimpleByParameterId(UUID numericParameterId) {
        return simpleRepo.findByNumericParameterId(numericParameterId).map(mapper::toDomain);
    }

    @Override
    public Optional<DynamicThresholdRule> findDynamicByParameterId(UUID numericParameterId) {
        return dynamicRepo.findByNumericParameterId(numericParameterId).map(mapper::toDomain);
    }

    @Override
    public Optional<TrendRule> findTrendByParameterId(UUID numericParameterId) {
        return trendRepo.findByNumericParameterId(numericParameterId).map(mapper::toDomain);
    }

    @Override
    public void deleteSimpleByParameterId(UUID numericParameterId) {
        simpleRepo.deleteByNumericParameterId(numericParameterId);
    }

    @Override
    public void deleteDynamicByParameterId(UUID numericParameterId) {
        // Bulk delete executes immediately; the DB cascades to time_slots.
        dynamicRepo.deleteByNumericParameterId(numericParameterId);
    }

    @Override
    public void deleteTrendByParameterId(UUID numericParameterId) {
        trendRepo.deleteByNumericParameterId(numericParameterId);
    }
}
