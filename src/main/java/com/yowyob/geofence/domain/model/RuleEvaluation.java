package com.yowyob.geofence.domain.model;

import java.util.UUID;

/**
 * Outcome of evaluating one configured rule against a measurement. A {@code null}
 * violation means the rule was evaluated and satisfied (used to reset debounce state).
 *
 * <p>{@code ruleId} tells apart several rules of the same type on one parameter (zones), so that
 * each keeps its own debounce state. Types limited to one rule per parameter use
 * {@link #SINGLE_RULE}.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record RuleEvaluation(RuleType ruleType, UUID ruleId, RuleViolation violation) {

    /** Rule id of the types that allow only one rule per parameter. */
    public static final UUID SINGLE_RULE = new UUID(0L, 0L);

    public RuleEvaluation {
        if (ruleType == null) {
            throw new IllegalArgumentException("ruleType cannot be null");
        }
        if (ruleId == null) {
            throw new IllegalArgumentException("ruleId cannot be null");
        }
    }

    public static RuleEvaluation ok(RuleType ruleType) {
        return ok(ruleType, SINGLE_RULE);
    }

    public static RuleEvaluation ok(RuleType ruleType, UUID ruleId) {
        return new RuleEvaluation(ruleType, ruleId, null);
    }

    public static RuleEvaluation violated(RuleViolation violation) {
        return violated(violation, SINGLE_RULE);
    }

    public static RuleEvaluation violated(RuleViolation violation, UUID ruleId) {
        return new RuleEvaluation(violation.ruleType(), ruleId, violation);
    }

    public boolean isViolated() {
        return violation != null;
    }
}
