package com.yowyob.geofence.domain.model;

/**
 * Transient result of a rule evaluation describing why a rule was violated.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record RuleViolation(
        RuleType ruleType,
        Severity severity,
        String triggeringValue,
        String message
) {
    public RuleViolation {
        if (ruleType == null) {
            throw new IllegalArgumentException("ruleType cannot be null");
        }
        if (severity == null) {
            severity = Severity.WARNING;
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message cannot be blank");
        }
    }

    public static RuleViolation of(RuleType ruleType, String triggeringValue, String message) {
        return new RuleViolation(ruleType, Severity.WARNING, triggeringValue, message);
    }
}
