package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.AlertEvaluationState;
import com.yowyob.geofence.domain.port.out.AlertStatePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertStateEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertStateId;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter for debounce state.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class AlertStatePersistenceAdapter implements AlertStatePersistencePort {

    private final AlertStateJpaRepository repository;

    public AlertStatePersistenceAdapter(AlertStateJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Map<RuleKey, AlertEvaluationState> findAll(UUID parameterId) {
        return repository.findAllByParameterId(parameterId).stream().collect(Collectors.toMap(
                state -> new RuleKey(state.getRuleType(), state.getRuleId()), AlertStateEntity::getCurrentState
        ));
    }

    @Override
    public void save(UUID parameterId, RuleKey rule, AlertEvaluationState state) {
        repository.save(new AlertStateEntity(parameterId, rule.ruleType(), rule.ruleId(), state, Instant.now()));
    }

    @Override
    public void delete(UUID parameterId, RuleKey rule) {
        repository.deleteById(new AlertStateId(parameterId, rule.ruleType(), rule.ruleId()));
    }

    @Override
    public void deleteAllByParameterId(UUID parameterId) {
        repository.deleteAllByParameterId(parameterId);
    }
}
