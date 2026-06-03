package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeospatialRuleModelTest {

    private final GeometryFactory gf = new GeometryFactory(new PrecisionModel(), 4326);

    private Point point(double x, double y) {
        return gf.createPoint(new Coordinate(x, y));
    }

    private Polygon square() {
        Coordinate[] ring = {
                new Coordinate(0, 0), new Coordinate(0, 1),
                new Coordinate(1, 1), new Coordinate(1, 0), new Coordinate(0, 0)
        };
        LinearRing shell = gf.createLinearRing(ring);
        return gf.createPolygon(shell);
    }

    private LineString line() {
        return gf.createLineString(new Coordinate[]{
                new Coordinate(0, 0), new Coordinate(1, 1), new Coordinate(2, 2)
        });
    }

    @Test
    void shouldCreateValidCircle() {
        CircleZoneRule rule = CircleZoneRule.create(UUID.randomUUID(), point(11.5, 3.8), 500, ZoneRuleType.INTERDITE_SORTIE);
        assertThat(rule.radiusMeters()).isEqualTo(500);
        assertThat(rule.center().getX()).isEqualTo(11.5);
    }

    @Test
    void shouldRejectNonPositiveRadius() {
        assertThatThrownBy(() -> CircleZoneRule.create(UUID.randomUUID(), point(0, 0), 0, ZoneRuleType.INTERDITE_SORTIE))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("radius");
    }

    @Test
    void shouldRejectNullZoneType() {
        assertThatThrownBy(() -> CircleZoneRule.create(UUID.randomUUID(), point(0, 0), 100, null))
                .isInstanceOf(InvalidRuleConfigurationException.class);
    }

    @Test
    void shouldCreateValidPolygon() {
        PolygonZoneRule rule = PolygonZoneRule.create(UUID.randomUUID(), square(), ZoneRuleType.INTERDITE_ENTREE);
        assertThat(rule.area().getExteriorRing().getNumPoints()).isEqualTo(5);
    }

    @Test
    void shouldCreateValidRoute() {
        PredefinedRoute route = PredefinedRoute.create(UUID.randomUUID(), "Tournée A", line(), 50, true);
        assertThat(route.name()).isEqualTo("Tournée A");
        assertThat(route.path().getNumPoints()).isEqualTo(3);
    }

    @Test
    void shouldRejectRouteWithBlankName() {
        assertThatThrownBy(() -> PredefinedRoute.create(UUID.randomUUID(), "  ", line(), 50, true))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("name");
    }

    @Test
    void shouldRejectRouteWithNonPositiveTolerance() {
        assertThatThrownBy(() -> PredefinedRoute.create(UUID.randomUUID(), "R", line(), -1, true))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("tolerance");
    }
}
