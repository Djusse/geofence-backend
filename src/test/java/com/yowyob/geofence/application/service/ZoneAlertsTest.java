package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.evaluator.GeospatialRuleEvaluator;
import com.yowyob.geofence.domain.model.AlertEvaluationState;
import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.domain.port.out.AlertStatePersistencePort;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.yowyob.geofence.domain.model.ZoneRuleType.INTERDITE_ENTREE;
import static com.yowyob.geofence.domain.model.ZoneRuleType.INTERDITE_SORTIE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Several zones on one parameter: every zone raises its own alerts (P13, P14, P15). */
class ZoneAlertsTest {

    private static final GeometryFactory GEOMETRY = new GeometryFactory(new PrecisionModel(), 4326);
    private static final Pattern ZONE_NAME = Pattern.compile("(?:autorisée|interdite) '([^']+)'");

    private final UUID parameterId = UUID.randomUUID();
    private final UUID objectId = UUID.randomUUID();
    private final Map<AlertStatePersistencePort.RuleKey, AlertEvaluationState> memory = new HashMap<>();
    private final List<String> alerts = new ArrayList<>();
    private GeospatialRulePersistencePort zones;
    private RuleEvaluationService service;

    @BeforeEach
    void setUp() {
        zones = mock(GeospatialRulePersistencePort.class);
        when(zones.findRouteByParameterId(any())).thenReturn(Optional.empty());
        AlertService alertService = mock(AlertService.class);
        when(alertService.raise(any(), any(), any(), any())).thenAnswer(call -> {
            Matcher name = ZONE_NAME.matcher(call.<RuleViolation>getArgument(3).message());
            assertThat(name.find()).isTrue();
            alerts.add(name.group(1));
            return null;
        });
        AlertStatePersistencePort states = new AlertStatePersistencePort() {
            @Override
            public Map<RuleKey, AlertEvaluationState> findAll(UUID parameter) {
                return Map.copyOf(memory);
            }

            @Override
            public void save(UUID parameter, RuleKey rule, AlertEvaluationState state) {
                memory.put(rule, state);
            }

            @Override
            public void delete(UUID parameter, RuleKey rule) {
                memory.remove(rule);
            }

            @Override
            public void deleteAllByParameterId(UUID parameter) {
                memory.clear();
            }
        };
        service = new RuleEvaluationService(List.of(new GeospatialRuleEvaluator(zones)), states, alertService, true);
    }

    @Test
    void leavingOneCircleAndEnteringAnotherRaisesBothAlerts() {
        circles(circle("Dépôt", 11.50, 3.86, INTERDITE_SORTIE), circle("Port", 11.563, 3.86, INTERDITE_ENTREE));

        assertThat(measure(11.50, 3.86)).isEmpty();
        assertThat(measure(11.563, 3.86)).containsExactly("Dépôt", "Port");
    }

    @Test
    void leavingTwoOverlappingCirclesRaisesBothAlerts() {
        circles(circle("C1", 11.500, 3.86, INTERDITE_SORTIE), circle("C2", 11.503, 3.86, INTERDITE_SORTIE));

        assertThat(measure(11.5015, 3.86)).isEmpty();
        assertThat(measure(11.73, 3.86)).containsExactly("C1", "C2");
    }

    @Test
    void circleAlreadyViolatedDoesNotHideTheNextOne() {
        circles(circle("Nord", 11.50, 3.96, INTERDITE_SORTIE), circle("Sud", 11.50, 3.80, INTERDITE_SORTIE));

        assertThat(measure(11.50, 3.80)).containsExactly("Nord");
        assertThat(measure(11.50, 3.80)).isEmpty();
        assertThat(measure(11.50, 3.70)).containsExactly("Sud");
        assertThat(measure(11.50, 3.70)).isEmpty();
    }

    @Test
    void newAlertOnlyAfterComingBack() {
        circles(circle("Dépôt", 11.50, 3.86, INTERDITE_SORTIE), circle("Port", 11.60, 3.86, INTERDITE_ENTREE));

        assertThat(measure(11.55, 3.86)).containsExactly("Dépôt");
        assertThat(measure(11.55, 3.86)).isEmpty();
        assertThat(measure(11.50, 3.86)).isEmpty();
        assertThat(measure(11.55, 3.86)).containsExactly("Dépôt");
    }

    @Test
    void movingBetweenAdjacentPolygonsAlertsInBothDirections() {
        polygons(polygon("A", 11.50, INTERDITE_ENTREE), polygon("B", 11.52, INTERDITE_ENTREE));

        assertThat(measure(11.50, 3.86)).containsExactly("A");
        assertThat(measure(11.52, 3.86)).containsExactly("B");
        assertThat(measure(11.50, 3.86)).containsExactly("A");
    }

    @Test
    void leavingTwoOverlappingPolygonsRaisesBothAlerts() {
        polygons(polygon("P1", 11.50, INTERDITE_SORTIE), polygon("P2", 11.505, INTERDITE_SORTIE));

        assertThat(measure(11.503, 3.86)).isEmpty();
        assertThat(measure(11.73, 3.86)).containsExactly("P1", "P2");
    }

    @Test
    void sendingTheSameZonesAgainDoesNotRepeatTheAlert() {
        circles(circle("Dépôt", 11.50, 3.86, INTERDITE_SORTIE));
        polygons(polygon("P", 11.50, INTERDITE_SORTIE));
        assertThat(measure(11.60, 3.86)).containsExactly("Dépôt", "P");

        circles(circle("Dépôt", 11.50, 3.86, INTERDITE_SORTIE));
        polygons(polygon("P", 11.50, INTERDITE_SORTIE));
        assertThat(measure(11.60, 3.86)).isEmpty();
    }

    @Test
    void removedZoneLeavesNoState() {
        circles(circle("Dépôt", 11.50, 3.86, INTERDITE_SORTIE));
        measure(11.60, 3.86);

        circles();
        assertThat(measure(11.60, 3.86)).isEmpty();
        assertThat(memory).isEmpty();

        circles(circle("Dépôt", 11.50, 3.86, INTERDITE_SORTIE));
        assertThat(measure(11.60, 3.86)).containsExactly("Dépôt");
    }

    private List<String> measure(double lon, double lat) {
        alerts.clear();
        ObjectParameter parameter =
                new GeospatialParameter(parameterId, objectId, "Position", "{}", Instant.now(), Instant.now());
        PlatformObject object = new PlatformObject(
                objectId, UUID.randomUUID(), "Camion", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        service.evaluate(
                object, parameter, ParameterMeasurement.geospatial(parameterId, point(lon, lat), null, Instant.now()),
                ResolvedRecipient.none(UUID.randomUUID())
        );
        return List.copyOf(alerts);
    }

    private void circles(CircleZoneRule... rules) {
        when(zones.findAllCirclesByParameterId(parameterId)).thenReturn(List.of(rules));
    }

    private void polygons(PolygonZoneRule... rules) {
        when(zones.findAllPolygonsByParameterId(parameterId)).thenReturn(List.of(rules));
    }

    private CircleZoneRule circle(String name, double lon, double lat, ZoneRuleType type) {
        return CircleZoneRule.create(parameterId, point(lon, lat), 500, type, name);
    }

    /** Square of 0.02 degree, so that zones 0.02 degree apart share an edge. */
    private PolygonZoneRule polygon(String name, double lon, ZoneRuleType type) {
        Polygon area = GEOMETRY.createPolygon(new Coordinate[]{
                new Coordinate(lon - 0.01, 3.85), new Coordinate(lon + 0.01, 3.85),
                new Coordinate(lon + 0.01, 3.87), new Coordinate(lon - 0.01, 3.87),
                new Coordinate(lon - 0.01, 3.85)
        });
        return PolygonZoneRule.create(parameterId, area, type, name);
    }

    private static Point point(double lon, double lat) {
        return GEOMETRY.createPoint(new Coordinate(lon, lat));
    }
}
