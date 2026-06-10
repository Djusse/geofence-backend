package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.AlertEvaluationState;
import com.yowyob.geofence.domain.model.RuleType;

import java.util.Optional;
import java.util.UUID;

/**
 * Output port for per-(parameter, rule type) debounce state.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface AlertStatePersistencePort {

    Optional<AlertEvaluationState> find(UUID parameterId, RuleType ruleType);

    void save(UUID parameterId, RuleType ruleType, AlertEvaluationState state);

    /** Delete all alert states for a given parameter (used on parameter deletion). */
    void deleteAllByParameterId(UUID parameterId);
}
