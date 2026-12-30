package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.RuleType;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite identifier for {@link AlertStateEntity}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public class AlertStateId implements Serializable {

    private UUID parameterId;
    private RuleType ruleType;
    private UUID ruleId;

    public AlertStateId() {
    }

    public AlertStateId(UUID parameterId, RuleType ruleType, UUID ruleId) {
        this.parameterId = parameterId;
        this.ruleType = ruleType;
        this.ruleId = ruleId;
    }

    public UUID getParameterId() { return parameterId; }
    public void setParameterId(UUID parameterId) { this.parameterId = parameterId; }
    public RuleType getRuleType() { return ruleType; }
    public void setRuleType(RuleType ruleType) { this.ruleType = ruleType; }
    public UUID getRuleId() { return ruleId; }
    public void setRuleId(UUID ruleId) { this.ruleId = ruleId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AlertStateId that)) return false;
        return Objects.equals(parameterId, that.parameterId) && ruleType == that.ruleType
                && Objects.equals(ruleId, that.ruleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(parameterId, ruleType, ruleId);
    }
}
