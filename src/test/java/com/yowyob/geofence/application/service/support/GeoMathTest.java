package com.yowyob.geofence.application.service.support;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

import static org.assertj.core.api.Assertions.assertThat;

class GeoMathTest {

    private final GeometryFactory gf = new GeometryFactory(new PrecisionModel(), 4326);

    private Point point(double lon, double lat) {
        return gf.createPoint(new Coordinate(lon, lat));
    }

    @Test
    void haversineIsZeroForSamePoint() {
        assertThat(GeoMath.haversineMeters(point(11.5, 3.86), point(11.5, 3.86))).isZero();
    }

    @Test
    void haversineApproximatesKnownDistance() {
        // ~111.32 km per degree of latitude near the equator.
        double d = GeoMath.haversineMeters(0.0, 0.0, 1.0, 0.0);
        assertThat(d).isBetween(110_000.0, 112_000.0);
    }

    @Test
    void distanceToLineStringIsZeroOnTheLine() {
        LineString line = gf.createLineString(new Coordinate[]{
                new Coordinate(0.0, 0.0), new Coordinate(0.0, 1.0)
        });
        double d = GeoMath.distanceToLineStringMeters(point(0.0, 0.5), line);
        assertThat(d).isLessThan(1.0);
    }

    @Test
    void distanceToLineStringMeasuresPerpendicularOffset() {
        LineString line = gf.createLineString(new Coordinate[]{
                new Coordinate(0.0, 0.0), new Coordinate(0.0, 1.0)
        });
        // ~0.01 deg lon east of the meridian at the equator ~= 1.11 km.
        double d = GeoMath.distanceToLineStringMeters(point(0.01, 0.5), line);
        assertThat(d).isBetween(1000.0, 1250.0);
    }

    @Test
    void remainingDistanceAtStartEqualsFullRouteLength() {
        LineString line = gf.createLineString(new Coordinate[]{
                new Coordinate(11.0, 3.0),
                new Coordinate(11.2, 3.0),
                new Coordinate(11.5, 3.5),
        });
        double full = GeoMath.haversineMeters(11.0, 3.0, 11.2, 3.0)
                + GeoMath.haversineMeters(11.2, 3.0, 11.5, 3.5);
        double remaining = GeoMath.remainingDistanceAlongLineMeters(point(11.0, 3.0), line);
        assertThat(remaining).isCloseTo(full, org.assertj.core.data.Offset.offset(full * 0.02));
    }

    @Test
    void remainingDistanceAtEndIsNearZero() {
        LineString line = gf.createLineString(new Coordinate[]{
                new Coordinate(11.0, 3.0),
                new Coordinate(11.5, 3.5),
        });
        double remaining = GeoMath.remainingDistanceAlongLineMeters(point(11.5, 3.5), line);
        assertThat(remaining).isLessThan(50.0);
    }

    @Test
    void remainingDistanceUsesAlongRouteNotBirdFlight() {
        LineString line = gf.createLineString(new Coordinate[]{
                new Coordinate(11.0, 3.0),
                new Coordinate(11.2, 3.0),
                new Coordinate(11.5, 3.5),
        });
        // Midpoint of first segment: half first leg + full second leg along route.
        double along = GeoMath.haversineMeters(11.1, 3.0, 11.2, 3.0)
                + GeoMath.haversineMeters(11.2, 3.0, 11.5, 3.5);
        double bird = GeoMath.haversineMeters(11.1, 3.0, 11.5, 3.5);
        double remaining = GeoMath.remainingDistanceAlongLineMeters(point(11.1, 3.0), line);
        assertThat(remaining).isCloseTo(along, org.assertj.core.data.Offset.offset(along * 0.02));
        assertThat(remaining).isGreaterThan(bird);
    }
}
