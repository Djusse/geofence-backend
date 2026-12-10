package com.yowyob.geofence.application.service.evaluator;

import com.yowyob.geofence.application.service.support.GeoMath;
import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.model.RuleEvaluation;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Evaluates GEOSPATIAL parameter rules (circle zone, polygon zone, predefined route).
 * Geometry maths are performed in Java so evaluation is independent of the database.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class GeospatialRuleEvaluator implements RuleEvaluator {

    private final GeospatialRulePersistencePort geoRules;

    public GeospatialRuleEvaluator(GeospatialRulePersistencePort geoRules) {
        this.geoRules = geoRules;
    }

    @Override
    public ParameterType supports() {
        return ParameterType.GEOSPATIAL;
    }

    @Override
    public List<RuleEvaluation> evaluate(ObjectParameter parameter, ParameterMeasurement latest) {
        Point point = latest.geoPoint();
        if (point == null) {
            return List.of();
        }
        List<RuleEvaluation> result = new ArrayList<>();

        // Every configured zone must be evaluated: a parameter can be watched against several
        // depots/sites at once (P4 - several circles and several polygons per parameter).
        for (CircleZoneRule rule : geoRules.findAllCirclesByParameterId(parameter.id())) {
            result.add(evaluateCircle(parameter, point, rule));
        }

        for (PolygonZoneRule rule : geoRules.findAllPolygonsByParameterId(parameter.id())) {
            result.add(evaluatePolygon(parameter, point, rule));
        }

        geoRules.findRouteByParameterId(parameter.id())
                .ifPresent(rule -> result.add(evaluateRoute(parameter, point, rule)));

        return result;
    }

    private RuleEvaluation evaluateCircle(ObjectParameter parameter, Point point, CircleZoneRule rule) {
        double distance = GeoMath.haversineMeters(rule.center(), point);
        boolean inside = distance <= rule.radiusMeters();
        boolean violated = rule.zoneRuleType() == ZoneRuleType.INTERDITE_SORTIE ? !inside : inside;
        if (!violated) {
            return RuleEvaluation.ok(RuleType.CIRCLE_ZONE);
        }
        String zone_label = rule.name() != null ? " '" + rule.name() + "'" : "";
        String message = rule.zoneRuleType() == ZoneRuleType.INTERDITE_SORTIE
                ? String.format("Object '%s' left the authorized circular zone%s (%.0f m from centre, radius %d m)",
                    parameter.name(), zone_label, distance, rule.radiusMeters())
                : String.format("Object '%s' entered the forbidden circular zone%s (%.0f m from centre, radius %d m)",
                    parameter.name(), zone_label, distance, rule.radiusMeters());
        return RuleEvaluation.violated(new RuleViolation(
                RuleType.CIRCLE_ZONE, Severity.CRITICAL, formatPoint(point), message
        ));
    }

    private RuleEvaluation evaluatePolygon(ObjectParameter parameter, Point point, PolygonZoneRule rule) {
        boolean inside = rule.area().covers(point);
        boolean violated = rule.zoneRuleType() == ZoneRuleType.INTERDITE_SORTIE ? !inside : inside;
        if (!violated) {
            return RuleEvaluation.ok(RuleType.POLYGON_ZONE);
        }
        String zone_label = rule.name() != null ? " '" + rule.name() + "'" : "";
        String message = rule.zoneRuleType() == ZoneRuleType.INTERDITE_SORTIE
                ? String.format("Object '%s' left the authorized polygon zone%s", parameter.name(), zone_label)
                : String.format("Object '%s' entered the forbidden polygon zone%s", parameter.name(), zone_label);
        return RuleEvaluation.violated(new RuleViolation(
                RuleType.POLYGON_ZONE, Severity.CRITICAL, formatPoint(point), message
        ));
    }

    private RuleEvaluation evaluateRoute(ObjectParameter parameter, Point point, PredefinedRoute rule) {
        if (!rule.active()) {
            return RuleEvaluation.ok(RuleType.ROUTE);
        }
        double distance = GeoMath.distanceToLineStringMeters(point, rule.path());
        if (distance <= rule.toleranceMeters()) {
            return RuleEvaluation.ok(RuleType.ROUTE);
        }
        String message = String.format(
                "Object '%s' deviated from route '%s' by %.0f m (tolerance %d m)",
                parameter.name(), rule.name(), distance, rule.toleranceMeters()
        );
        return RuleEvaluation.violated(new RuleViolation(
                RuleType.ROUTE, Severity.CRITICAL, formatPoint(point), message
        ));
    }

    private String formatPoint(Point point) {
        return String.format("%.6f,%.6f", point.getY(), point.getX());
    }
}
