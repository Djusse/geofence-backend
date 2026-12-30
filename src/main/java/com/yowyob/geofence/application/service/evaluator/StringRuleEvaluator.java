package com.yowyob.geofence.application.service.evaluator;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.model.RuleEvaluation;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Evaluates a STRING parameter against its declared possible values. A value whose
 * {@code triggersAlert} flag is set raises an alert; an unknown value is logged but
 * (per design decision) does not raise an alert.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class StringRuleEvaluator implements RuleEvaluator {

    private static final Logger LOG = LoggerFactory.getLogger(StringRuleEvaluator.class);

    private final PossibleValuePersistencePort possibleValues;

    public StringRuleEvaluator(PossibleValuePersistencePort possibleValues) {
        this.possibleValues = possibleValues;
    }

    @Override
    public ParameterType supports() {
        return ParameterType.STRING;
    }

    @Override
    public List<RuleEvaluation> evaluate(ObjectParameter parameter, ParameterMeasurement latest) {
        List<PossibleValue> values = possibleValues.findAllByStringParameterId(parameter.id());
        if (values.isEmpty()) {
            return List.of();
        }
        String received = latest.stringValue();
        if (received == null) {
            return List.of();
        }
        String normalized = received.trim().toLowerCase();

        PossibleValue match = values.stream()
                .filter(v -> v.normalized().equals(normalized))
                .findFirst()
                .orElse(null);

        if (match == null) {
            LOG.info("Unknown value '{}' received for STRING parameter {} ({}); no alert raised",
                    received, parameter.name(), parameter.id());
            return List.of(RuleEvaluation.ok(RuleType.POSSIBLE_VALUE));
        }
        if (match.triggersAlert()) {
            String message = "Objet {objet} : la valeur '" + match.value() + "' reçue pour le paramètre '"
                    + parameter.name() + "' est configurée pour déclencher une alerte";
            return List.of(RuleEvaluation.violated(
                    new RuleViolation(RuleType.POSSIBLE_VALUE, Severity.CRITICAL, match.value(), message)
            ));
        }
        return List.of(RuleEvaluation.ok(RuleType.POSSIBLE_VALUE));
    }
}
