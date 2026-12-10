package com.yowyob.geofence.application.service.evaluator;

import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.model.RuleEvaluation;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeospatialRuleEvaluatorTest {

    private final GeometryFactory gf = new GeometryFactory(new PrecisionModel(), 4326);

    private GeospatialRulePersistencePort geoRules;
    private GeospatialRuleEvaluator evaluator;
    private ObjectParameter param;
    private UUID parameterId;

    @BeforeEach
    void setUp() {
        geoRules = mock(GeospatialRulePersistencePort.class);
        evaluator = new GeospatialRuleEvaluator(geoRules);
        parameterId = UUID.randomUUID();
        param = new GeospatialParameter(parameterId, UUID.randomUUID(), "pos", "{}", Instant.now(), Instant.now());
        when(geoRules.findAllCirclesByParameterId(parameterId)).thenReturn(List.of());
        when(geoRules.findAllPolygonsByParameterId(parameterId)).thenReturn(List.of());
        when(geoRules.findRouteByParameterId(parameterId)).thenReturn(Optional.empty());
    }

    private Point point(double lon, double lat) {
        Point p = gf.createPoint(new Coordinate(lon, lat));
        p.setSRID(4326);
        return p;
    }

    private ParameterMeasurement measure(double lon, double lat) {
        return ParameterMeasurement.geospatial(parameterId, point(lon, lat), null, Instant.now());
    }

    @Test
    void circleNoExitRaisesWhenOutside() {
        when(geoRules.findAllCirclesByParameterId(parameterId)).thenReturn(List.of(
                CircleZoneRule.create(parameterId, point(11.50, 3.86), 1000, ZoneRuleType.INTERDITE_SORTIE)
        ));
        List<RuleEvaluation> result = evaluator.evaluate(param, measure(11.60, 3.86));
        assertThat(result).hasSize(1);
        assertThat(result.get(0).ruleType()).isEqualTo(RuleType.CIRCLE_ZONE);
        assertThat(result.get(0).isViolated()).isTrue();
    }

    @Test
    void circleNoExitIsOkWhenInside() {
        when(geoRules.findAllCirclesByParameterId(parameterId)).thenReturn(List.of(
                CircleZoneRule.create(parameterId, point(11.50, 3.86), 1000, ZoneRuleType.INTERDITE_SORTIE)
        ));
        assertThat(evaluator.evaluate(param, measure(11.5005, 3.86)).get(0).isViolated()).isFalse();
    }

    /**
     * P4 : a parameter can watch several circles at once; every configured zone must be
     * evaluated and reported separately (named zones in the alert message).
     */
    @Test
    void everyConfiguredCircleIsEvaluated() {
        when(geoRules.findAllCirclesByParameterId(parameterId)).thenReturn(List.of(
                CircleZoneRule.create(parameterId, point(11.50, 3.86), 1000, ZoneRuleType.INTERDITE_SORTIE, "Dépôt A"),
                CircleZoneRule.create(parameterId, point(11.90, 3.86), 500, ZoneRuleType.INTERDITE_ENTREE, "Dépôt B")
        ));
        // Outside circle A (violation) and outside circle B (no violation).
        List<RuleEvaluation> result = evaluator.evaluate(param, measure(11.60, 3.86));
        assertThat(result).hasSize(2);
        assertThat(result).extracting(RuleEvaluation::isViolated).containsExactly(true, false);
    }

    @Test
    void polygonNoEntryRaisesWhenInside() {
        Polygon square = square(11.49, 3.85, 11.51, 3.87);
        Polygon second = square(12.49, 4.85, 12.51, 4.87);
        when(geoRules.findAllPolygonsByParameterId(parameterId)).thenReturn(List.of(
                PolygonZoneRule.create(parameterId, square, ZoneRuleType.INTERDITE_ENTREE),
                PolygonZoneRule.create(parameterId, second, ZoneRuleType.INTERDITE_ENTREE, "Entrepôt nord")
        ));
        List<RuleEvaluation> result = evaluator.evaluate(param, measure(11.50, 3.86));
        assertThat(result).hasSize(2);
        assertThat(result.get(0).ruleType()).isEqualTo(RuleType.POLYGON_ZONE);
        assertThat(result.get(0).isViolated()).isTrue();
        assertThat(result.get(1).isViolated()).isFalse();
    }

    @Test
    void routeDeviationRaisesAlert() {
        LineString line = gf.createLineString(new Coordinate[]{
                new Coordinate(11.50, 3.85), new Coordinate(11.50, 3.90)
        });
        when(geoRules.findRouteByParameterId(parameterId)).thenReturn(Optional.of(
                PredefinedRoute.create(parameterId, "Main", line, 50, true)
        ));
        // ~0.01 deg east ~ 1.1 km off the route, well beyond 50 m tolerance.
        List<RuleEvaluation> result = evaluator.evaluate(param, measure(11.51, 3.87));
        assertThat(result.get(0).ruleType()).isEqualTo(RuleType.ROUTE);
        assertThat(result.get(0).isViolated()).isTrue();
    }

    @Test
    void routeOnPathIsOk() {
        LineString line = gf.createLineString(new Coordinate[]{
                new Coordinate(11.50, 3.85), new Coordinate(11.50, 3.90)
        });
        when(geoRules.findRouteByParameterId(parameterId)).thenReturn(Optional.of(
                PredefinedRoute.create(parameterId, "Main", line, 50, true)
        ));
        assertThat(evaluator.evaluate(param, measure(11.50, 3.87)).get(0).isViolated()).isFalse();
    }

    private Polygon square(double minLon, double minLat, double maxLon, double maxLat) {
        LinearRing ring = gf.createLinearRing(new Coordinate[]{
                new Coordinate(minLon, minLat),
                new Coordinate(maxLon, minLat),
                new Coordinate(maxLon, maxLat),
                new Coordinate(minLon, maxLat),
                new Coordinate(minLon, minLat)
        });
        return gf.createPolygon(ring);
    }
}
