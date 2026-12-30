package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.AlertEvaluationState;
import com.yowyob.geofence.domain.model.RuleType;

import java.util.Map;
import java.util.UUID;

/**
 * Output port for per-(parameter, rule) debounce state.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface AlertStatePersistencePort {

    /** One rule of a parameter; {@code ruleId} separates the zones of the same type. */
    record RuleKey(RuleType ruleType, UUID ruleId) {
    }

    Map<RuleKey, AlertEvaluationState> findAll(UUID parameterId);

    void save(UUID parameterId, RuleKey rule, AlertEvaluationState state);

    /** Forgets a rule that no longer exists. */
    void delete(UUID parameterId, RuleKey rule);

    /** Delete all alert states for a given parameter (used on parameter deletion). */
    void deleteAllByParameterId(UUID parameterId);
}
