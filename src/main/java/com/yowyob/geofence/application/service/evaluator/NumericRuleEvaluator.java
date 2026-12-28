package com.yowyob.geofence.application.service.evaluator;

import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.RuleEvaluation;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TimeSlot;
import com.yowyob.geofence.domain.model.TrendRule;
import com.yowyob.geofence.domain.port.out.NumericRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Evaluates NUMERIC parameter rules (simple threshold, dynamic threshold, trend).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class NumericRuleEvaluator implements RuleEvaluator {

    private final NumericRulePersistencePort numericRules;
    private final ParameterMeasurementPersistencePort measurements;
    private final ZoneId zone;

    public NumericRuleEvaluator(
            NumericRulePersistencePort numericRules,
            ParameterMeasurementPersistencePort measurements
    ) {
        this.numericRules = numericRules;
        this.measurements = measurements;
        this.zone = ZoneId.systemDefault();
    }

    @Override
    public ParameterType supports() {
        return ParameterType.NUMERIC;
    }

    @Override
    public List<RuleEvaluation> evaluate(ObjectParameter parameter, ParameterMeasurement latest) {
        BigDecimal value = latest.numericValue();
        if (value == null) {
            return List.of();
        }
        List<RuleEvaluation> result = new ArrayList<>();

        numericRules.findSimpleByParameterId(parameter.id())
                .ifPresent(rule -> result.add(evaluateSimple(parameter, value, rule)));

        numericRules.findDynamicByParameterId(parameter.id())
                .ifPresent(rule -> result.add(evaluateDynamic(parameter, value, latest.recordedAt(), rule)));

        numericRules.findTrendByParameterId(parameter.id())
                .ifPresent(rule -> result.add(evaluateTrend(parameter, latest, rule)));

        return result;
    }

    private RuleEvaluation evaluateSimple(ObjectParameter parameter, BigDecimal value, SimpleThresholdRule rule) {
        RuleViolation violation = checkInterval(
                parameter, value, RuleType.SIMPLE_THRESHOLD,
                rule.minThreshold(), rule.maxThreshold(), rule.alertIfBelow(), rule.alertIfAbove(), null
        );
        return violation == null ? RuleEvaluation.ok(RuleType.SIMPLE_THRESHOLD) : RuleEvaluation.violated(violation);
    }

    private RuleEvaluation evaluateDynamic(
            ObjectParameter parameter, BigDecimal value, Instant recordedAt, DynamicThresholdRule rule
    ) {
        LocalTime time = LocalTime.ofInstant(recordedAt, zone);
        Optional<TimeSlot> active = rule.timeSlots().stream()
                .filter(slot -> covers(slot, time))
                .findFirst();
        if (active.isEmpty()) {
            return RuleEvaluation.ok(RuleType.DYNAMIC_THRESHOLD);
        }
        TimeSlot slot = active.get();
        String slotLabel = slot.startTime() + "-" + slot.endTime();
        RuleViolation violation = checkInterval(
                parameter, value, RuleType.DYNAMIC_THRESHOLD,
                slot.minThreshold(), slot.maxThreshold(), slot.alertIfBelow(), slot.alertIfAbove(), slotLabel
        );
        return violation == null ? RuleEvaluation.ok(RuleType.DYNAMIC_THRESHOLD) : RuleEvaluation.violated(violation);
    }

    private RuleEvaluation evaluateTrend(
            ObjectParameter parameter, ParameterMeasurement latest, TrendRule rule
    ) {
        BigDecimal value = latest.numericValue();
        Instant since = latest.recordedAt().minus(Duration.ofMinutes(rule.durationMinutes()));
        // Only the oldest reading of the window matters: the window itself can hold thousands of them.
        BigDecimal baseline = measurements.findFirstBetween(parameter.id(), since, latest.recordedAt(), 1).stream()
                .filter(m -> !m.id().equals(latest.id()))
                .map(ParameterMeasurement::numericValue)
                .findFirst()
                .orElse(null);
        if (baseline == null || baseline.signum() == 0) {
            return RuleEvaluation.ok(RuleType.TREND);
        }
        BigDecimal deltaPct = value.subtract(baseline)
                .multiply(BigDecimal.valueOf(100))
                .divide(baseline.abs(), 4, RoundingMode.HALF_UP);
        BigDecimal threshold = rule.percentage();

        boolean violated = switch (rule.trendType()) {
            case HAUSSE -> deltaPct.compareTo(threshold) >= 0;
            case BAISSE -> deltaPct.compareTo(threshold.negate()) <= 0;
            case VARIATION -> deltaPct.abs().compareTo(threshold) >= 0;
        };
        if (!violated) {
            return RuleEvaluation.ok(RuleType.TREND);
        }
        String message = String.format(
                "Objet {objet} : le paramètre '%s' a varié de %s%% en %d min (seuil de tendance %s : %s%%), de %s à %s",
                parameter.name(), deltaPct.stripTrailingZeros().toPlainString(), rule.durationMinutes(),
                String.valueOf(rule.trendType()).toLowerCase(), threshold.stripTrailingZeros().toPlainString(),
                baseline.stripTrailingZeros().toPlainString(), value.stripTrailingZeros().toPlainString()
        );
        return RuleEvaluation.violated(new RuleViolation(
                RuleType.TREND, Severity.CRITICAL, value.stripTrailingZeros().toPlainString(), message
        ));
    }

    private RuleViolation checkInterval(
            ObjectParameter parameter, BigDecimal value, RuleType ruleType,
            BigDecimal min, BigDecimal max, boolean alertIfBelow, boolean alertIfAbove, String slotLabel
    ) {
        String suffix = slotLabel == null ? "" : " pendant la plage " + slotLabel;
        if (alertIfBelow && min != null && value.compareTo(min) < 0) {
            String message = String.format(
                    "Objet {objet} : la valeur %2$s du paramètre '%1$s' est inférieure au minimum %3$s%4$s",
                    parameter.name(), value.stripTrailingZeros().toPlainString(),
                    min.stripTrailingZeros().toPlainString(), suffix
            );
            return new RuleViolation(ruleType, Severity.CRITICAL, value.stripTrailingZeros().toPlainString(), message);
        }
        if (alertIfAbove && max != null && value.compareTo(max) > 0) {
            String message = String.format(
                    "Objet {objet} : la valeur %2$s du paramètre '%1$s' dépasse le maximum %3$s%4$s",
                    parameter.name(), value.stripTrailingZeros().toPlainString(),
                    max.stripTrailingZeros().toPlainString(), suffix
            );
            return new RuleViolation(ruleType, Severity.CRITICAL, value.stripTrailingZeros().toPlainString(), message);
        }
        return null;
    }

    private boolean covers(TimeSlot slot, LocalTime time) {
        LocalTime start = slot.startTime();
        LocalTime end = slot.endTime();
        if (!slot.wrapsMidnight()) {
            return !time.isBefore(start) && time.isBefore(end);
        }
        return !time.isBefore(start) || time.isBefore(end);
    }
}
