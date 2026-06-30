package com.yowyob.geofence.application.service.evaluator;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.RuleEvaluation;

import java.util.List;

/**
 * Strategy that evaluates the rules configured on a parameter against its latest
 * measurement. Each returned {@link RuleEvaluation} carries the rule type and either
 * a violation or {@code null} (rule satisfied), enabling debounce.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface RuleEvaluator {

    ParameterType supports();

    List<RuleEvaluation> evaluate(ObjectParameter parameter, ParameterMeasurement latest);
}
