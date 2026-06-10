package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.AlertEvaluationState;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.port.out.AlertStatePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertStateEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertStateId;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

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
    public Optional<AlertEvaluationState> find(UUID parameterId, RuleType ruleType) {
        return repository.findById(new AlertStateId(parameterId, ruleType))
                .map(AlertStateEntity::getCurrentState);
    }

    @Override
    public void save(UUID parameterId, RuleType ruleType, AlertEvaluationState state) {
        repository.save(new AlertStateEntity(parameterId, ruleType, state, Instant.now()));
    }

    @Override
    public void deleteAllByParameterId(UUID parameterId) {
        repository.deleteAllByParameterId(parameterId);
    }
}
