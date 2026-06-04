package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.evaluator.RuleEvaluator;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertEvaluationState;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.model.RuleEvaluation;
import com.yowyob.geofence.domain.port.out.AlertStatePersistencePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Evaluation agent: applies all rules configured on a parameter to its latest
 * measurement and raises alerts on OK -&gt; VIOLATED transitions (debounced).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class RuleEvaluationService {

    private final Map<ParameterType, RuleEvaluator> evaluators = new EnumMap<>(ParameterType.class);
    private final AlertStatePersistencePort states;
    private final AlertService alertService;
    private final boolean debounceEnabled;

    public RuleEvaluationService(
            List<RuleEvaluator> evaluatorBeans,
            AlertStatePersistencePort states,
            AlertService alertService,
            @Value("${geofence.alerts.debounce-enabled:true}") boolean debounceEnabled
    ) {
        for (RuleEvaluator evaluator : evaluatorBeans) {
            evaluators.put(evaluator.supports(), evaluator);
        }
        this.states = states;
        this.alertService = alertService;
        this.debounceEnabled = debounceEnabled;
    }

    /**
     * Evaluates the parameter and returns the alerts that were freshly raised.
     */
    public List<Alert> evaluate(
            PlatformObject object,
            ObjectParameter parameter,
            ParameterMeasurement measurement,
            ResolvedRecipient recipient
    ) {
        RuleEvaluator evaluator = evaluators.get(parameter.parameter_type());
        if (evaluator == null) {
            return List.of();
        }
        List<Alert> raised = new ArrayList<>();
        for (RuleEvaluation evaluation : evaluator.evaluate(parameter, measurement)) {
            AlertEvaluationState previous = states
                    .find(parameter.id(), evaluation.ruleType())
                    .orElse(AlertEvaluationState.OK);

            if (evaluation.isViolated()) {
                boolean suppressed = debounceEnabled && previous == AlertEvaluationState.VIOLATED;
                if (!suppressed) {
                    raised.add(alertService.raise(object, parameter, recipient, evaluation.violation()));
                }
                states.save(parameter.id(), evaluation.ruleType(), AlertEvaluationState.VIOLATED);
            } else if (previous == AlertEvaluationState.VIOLATED) {
                states.save(parameter.id(), evaluation.ruleType(), AlertEvaluationState.OK);
            }
        }
        return raised;
    }
}
