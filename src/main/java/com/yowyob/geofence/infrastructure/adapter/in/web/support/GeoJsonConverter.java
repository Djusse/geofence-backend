package com.yowyob.geofence.infrastructure.adapter.in.web.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;
import org.locationtech.jts.io.geojson.GeoJsonReader;
import org.locationtech.jts.io.geojson.GeoJsonWriter;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Converts between GeoJSON geometry payloads (as plain maps) and JTS geometries
 * (SRID 4326 / WGS84).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Component
public class GeoJsonConverter {

    public static final int SRID_WGS84 = 4326;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final GeometryFactory geometryFactory =
            new GeometryFactory(new PrecisionModel(), SRID_WGS84);

    public Point readPoint(Map<String, Object> geoJson) {
        Geometry geometry = read(geoJson);
        if (!(geometry instanceof Point point)) {
            throw new InvalidRuleConfigurationException("Expected a GeoJSON Point geometry");
        }
        return point;
    }

    public Polygon readPolygon(Map<String, Object> geoJson) {
        Geometry geometry = read(geoJson);
        if (!(geometry instanceof Polygon polygon)) {
            throw new InvalidRuleConfigurationException("Expected a GeoJSON Polygon geometry");
        }
        return polygon;
    }

    public LineString readLineString(Map<String, Object> geoJson) {
        Geometry geometry = read(geoJson);
        if (!(geometry instanceof LineString lineString)) {
            throw new InvalidRuleConfigurationException("Expected a GeoJSON LineString geometry");
        }
        return lineString;
    }

    private Geometry read(Map<String, Object> geoJson) {
        if (geoJson == null || geoJson.isEmpty()) {
            throw new InvalidRuleConfigurationException("Geometry is required");
        }
        try {
            String json = MAPPER.writeValueAsString(geoJson);
            Geometry geometry = new GeoJsonReader(geometryFactory).read(json);
            if (geometry == null || geometry.isEmpty()) {
                throw new InvalidRuleConfigurationException("Geometry must not be empty");
            }
            geometry.setSRID(SRID_WGS84);
            return geometry;
        } catch (InvalidRuleConfigurationException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidRuleConfigurationException("Invalid GeoJSON geometry: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> toMap(Geometry geometry) {
        if (geometry == null) {
            return null;
        }
        GeoJsonWriter writer = new GeoJsonWriter();
        writer.setEncodeCRS(false);
        try {
            return MAPPER.readValue(writer.write(geometry), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new InvalidRuleConfigurationException("Failed to serialize geometry: " + e.getMessage());
        }
    }
}
