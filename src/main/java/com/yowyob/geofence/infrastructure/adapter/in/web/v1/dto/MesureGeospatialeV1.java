package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * Geospatial measurement value for {@code /v1} GPS endpoints.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record MesureGeospatialeV1(
        PointGeoJsonV1 position,
        Double altitudeMetres,
        Double precisionMetres,
        Double vitesseKmh,
        Double capDegres
) {
}
