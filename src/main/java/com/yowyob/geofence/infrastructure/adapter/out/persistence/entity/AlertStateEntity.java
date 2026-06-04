package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.AlertEvaluationState;
import com.yowyob.geofence.domain.model.RuleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for per-(parameter, rule type) debounce state.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Entity
@Table(name = "alert_states")
@IdClass(AlertStateId.class)
public class AlertStateEntity {

    @Id
    @Column(name = "parameter_id", nullable = false)
    private UUID parameterId;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 30)
    private RuleType ruleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_state", nullable = false, length = 20)
    private AlertEvaluationState currentState;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    public AlertStateEntity() {
    }

    public AlertStateEntity(UUID parameterId, RuleType ruleType, AlertEvaluationState currentState, Instant changedAt) {
        this.parameterId = parameterId;
        this.ruleType = ruleType;
        this.currentState = currentState;
        this.changedAt = changedAt;
    }

    public UUID getParameterId() { return parameterId; }
    public void setParameterId(UUID parameterId) { this.parameterId = parameterId; }
    public RuleType getRuleType() { return ruleType; }
    public void setRuleType(RuleType ruleType) { this.ruleType = ruleType; }
    public AlertEvaluationState getCurrentState() { return currentState; }
    public void setCurrentState(AlertEvaluationState currentState) { this.currentState = currentState; }
    public Instant getChangedAt() { return changedAt; }
    public void setChangedAt(Instant changedAt) { this.changedAt = changedAt; }
}
