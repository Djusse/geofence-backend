package com.yowyob.geofence.application.service.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Parses raw device values (from a JSON map) into the typed forms used by each
 * parameter type. Geospatial values accept either {@code {"lat":..,"lng":..}},
 * {@code {"latitude":..,"longitude":..}}, a GeoJSON Point, or a {@code [lon, lat]} array.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class MeasurementValueParser {

    public static final int SRID_WGS84 = 4326;

    private final GeometryFactory geometryFactory =
            new GeometryFactory(new PrecisionModel(), SRID_WGS84);

    private final ObjectMapper objectMapper = new ObjectMapper();

    public BigDecimal parseNumeric(Object raw) {
        if (raw == null) {
            throw new IllegalArgumentException("numeric value is required");
        }
        if (raw instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        try {
            return new BigDecimal(raw.toString().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("value '" + raw + "' is not a valid number");
        }
    }

    public String parseString(Object raw) {
        if (raw == null) {
            throw new IllegalArgumentException("string value is required");
        }
        String value = raw.toString().trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("string value is required");
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    public Point parsePoint(Object raw) {
        if (raw == null) {
            throw new IllegalArgumentException("geospatial value is required");
        }
        // Si la valeur est une String JSON (ex: "{\"lat\": 3.86, \"lng\": 11.51}"),
        // on la désérialise d'abord en Map ou List via Jackson.
        if (raw instanceof String str) {
            String trimmed = str.trim();
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                try {
                    if (trimmed.startsWith("{")) {
                        Map<String, Object> parsed = objectMapper.readValue(trimmed,
                                new TypeReference<Map<String, Object>>() {});
                        return parsePoint(parsed);
                    } else {
                        List<Object> parsed = objectMapper.readValue(trimmed,
                                new TypeReference<List<Object>>() {});
                        return parsePoint(parsed);
                    }
                } catch (Exception e) {
                    throw new IllegalArgumentException("invalid geospatial JSON string: " + str, e);
                }
            }
            throw new IllegalArgumentException("unsupported geospatial string value: " + str);
        }
        if (raw instanceof Map<?, ?> map) {
            Map<String, Object> m = (Map<String, Object>) map;
            if (m.containsKey("coordinates")) {
                Object coords = m.get("coordinates");
                if (coords instanceof List<?> list && list.size() >= 2) {
                    return point(toDouble(list.get(0)), toDouble(list.get(1)));
                }
                throw new IllegalArgumentException("invalid GeoJSON coordinates");
            }
            Double lat = firstNonNull(m, "lat", "latitude");
            Double lng = firstNonNull(m, "lng", "lon", "long", "longitude");
            if (lat != null && lng != null) {
                return point(lng, lat);
            }
            throw new IllegalArgumentException("geospatial value must provide lat/lng or GeoJSON coordinates");
        }
        if (raw instanceof List<?> list && list.size() >= 2) {
            return point(toDouble(list.get(0)), toDouble(list.get(1)));
        }
        throw new IllegalArgumentException("unsupported geospatial value: " + raw);
    }

    private Point point(double lon, double lat) {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("coordinates out of range (lat " + lat + ", lon " + lon + ")");
        }
        Point p = geometryFactory.createPoint(new Coordinate(lon, lat));
        p.setSRID(SRID_WGS84);
        return p;
    }

    private Double firstNonNull(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            if (map.get(key) != null) {
                return toDouble(map.get(key));
            }
        }
        return null;
    }

    private double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(value.toString().trim());
    }
}
