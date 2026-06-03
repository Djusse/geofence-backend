package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TrendRule;

import java.util.Optional;
import java.util.UUID;

/**
 * Output port for NUMERIC parameter rule persistence.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public interface NumericRulePersistencePort {

    SimpleThresholdRule saveSimple(SimpleThresholdRule rule);
    DynamicThresholdRule saveDynamic(DynamicThresholdRule rule);
    TrendRule saveTrend(TrendRule rule);

    Optional<SimpleThresholdRule> findSimpleByParameterId(UUID numericParameterId);
    Optional<DynamicThresholdRule> findDynamicByParameterId(UUID numericParameterId);
    Optional<TrendRule> findTrendByParameterId(UUID numericParameterId);

    void deleteSimpleByParameterId(UUID numericParameterId);
    void deleteDynamicByParameterId(UUID numericParameterId);
    void deleteTrendByParameterId(UUID numericParameterId);
}
