package com.yowyob.geofence.domain.model;

/**
 * Outcome of evaluating one configured rule against a measurement. A {@code null}
 * violation means the rule was evaluated and satisfied (used to reset debounce state).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record RuleEvaluation(RuleType ruleType, RuleViolation violation) {

    public RuleEvaluation {
        if (ruleType == null) {
            throw new IllegalArgumentException("ruleType cannot be null");
        }
    }

    public static RuleEvaluation ok(RuleType ruleType) {
        return new RuleEvaluation(ruleType, null);
    }

    public static RuleEvaluation violated(RuleViolation violation) {
        return new RuleEvaluation(violation.ruleType(), violation);
    }

    public boolean isViolated() {
        return violation != null;
    }
}
