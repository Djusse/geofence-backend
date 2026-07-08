package com.yowyob.geofence.application.service.support;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;

/**
 * Geodesic helpers used by geospatial rule evaluation. Coordinates follow JTS
 * convention: {@code x = longitude}, {@code y = latitude} (degrees, WGS84).
 *
 * <p>Distances are computed in Java so the same evaluation works against PostGIS
 * in production and H2 in tests.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public final class GeoMath {

    private static final double EARTH_RADIUS_M = 6_371_000.0;
    private static final double METERS_PER_DEG_LAT = 111_320.0;

    private GeoMath() {
    }

    /** Great-circle distance in metres between two points. */
    public static double haversineMeters(Point a, Point b) {
        return haversineMeters(a.getY(), a.getX(), b.getY(), b.getX());
    }

    public static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double sinLat = Math.sin(dLat / 2);
        double sinLon = Math.sin(dLon / 2);
        double h = sinLat * sinLat
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * sinLon * sinLon;
        return 2 * EARTH_RADIUS_M * Math.asin(Math.min(1.0, Math.sqrt(h)));
    }

    /**
     * Minimum distance in metres from a point to a polyline, using a local
     * equirectangular projection centred on the point (accurate for the small
     * corridor distances relevant to route monitoring).
     */
    public static double distanceToLineStringMeters(Point p, LineString line) {
        double lat0 = p.getY();
        double mPerDegLon = METERS_PER_DEG_LAT * Math.cos(Math.toRadians(lat0));
        double px = 0.0;
        double py = 0.0;

        Coordinate[] coords = line.getCoordinates();
        double min = Double.MAX_VALUE;
        for (int i = 0; i < coords.length - 1; i++) {
            double ax = (coords[i].x - p.getX()) * mPerDegLon;
            double ay = (coords[i].y - lat0) * METERS_PER_DEG_LAT;
            double bx = (coords[i + 1].x - p.getX()) * mPerDegLon;
            double by = (coords[i + 1].y - lat0) * METERS_PER_DEG_LAT;
            double d = pointToSegment(px, py, ax, ay, bx, by);
            if (d < min) {
                min = d;
            }
        }
        return min;
    }

    private static double pointToSegment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double lengthSq = dx * dx + dy * dy;
        if (lengthSq == 0.0) {
            return Math.hypot(px - ax, py - ay);
        }
        double t = ((px - ax) * dx + (py - ay) * dy) / lengthSq;
        t = Math.max(0.0, Math.min(1.0, t));
        double projX = ax + t * dx;
        double projY = ay + t * dy;
        return Math.hypot(px - projX, py - projY);
    }

    /**
     * Remaining distance in metres from a point to the end of a polyline, measured
     * along the route (orthogonal projection onto the closest segment, then sum of
     * segment lengths ahead).
     */
    public static double remainingDistanceAlongLineMeters(Point p, LineString line) {
        Coordinate[] coords = line.getCoordinates();
        if (coords.length < 2) {
            return 0.0;
        }

        double lat0 = p.getY();
        double mPerDegLon = METERS_PER_DEG_LAT * Math.cos(Math.toRadians(lat0));
        double px = 0.0;
        double py = 0.0;

        int bestSegment = 0;
        double bestT = 0.0;
        double minDist = Double.MAX_VALUE;

        for (int i = 0; i < coords.length - 1; i++) {
            double ax = (coords[i].x - p.getX()) * mPerDegLon;
            double ay = (coords[i].y - lat0) * METERS_PER_DEG_LAT;
            double bx = (coords[i + 1].x - p.getX()) * mPerDegLon;
            double by = (coords[i + 1].y - lat0) * METERS_PER_DEG_LAT;

            double dx = bx - ax;
            double dy = by - ay;
            double lengthSq = dx * dx + dy * dy;
            double t = 0.0;
            if (lengthSq > 0.0) {
                t = ((px - ax) * dx + (py - ay) * dy) / lengthSq;
                t = Math.max(0.0, Math.min(1.0, t));
            }
            double projX = ax + t * dx;
            double projY = ay + t * dy;
            double d = Math.hypot(px - projX, py - projY);
            if (d < minDist) {
                minDist = d;
                bestSegment = i;
                bestT = t;
            }
        }

        Coordinate projection = interpolate(coords[bestSegment], coords[bestSegment + 1], bestT);
        double remaining = haversineMeters(
                projection.y, projection.x,
                coords[bestSegment + 1].y, coords[bestSegment + 1].x
        );
        for (int i = bestSegment + 1; i < coords.length - 1; i++) {
            remaining += haversineMeters(
                    coords[i].y, coords[i].x,
                    coords[i + 1].y, coords[i + 1].x
            );
        }
        return remaining;
    }

    private static Coordinate interpolate(Coordinate start, Coordinate end, double t) {
        return new Coordinate(
                start.x + t * (end.x - start.x),
                start.y + t * (end.y - start.y)
        );
    }
}
