package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.support.GeoMath;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.EstimationETAV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.HistoriqueTrajetV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PositionObjetV1;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class V1ObjetGeoServiceTest {

    private static final GeometryFactory GF =
            new GeometryFactory(new PrecisionModel(), 4326);

    private ManagePlatformObjectUseCase objects;
    private ParameterPersistencePort parameters;
    private ParameterMeasurementPersistencePort measurements;
    private GeospatialRulePersistencePort geoRules;
    private V1ObjetGeoService service;

    private UUID platformId;
    private UUID objectId;
    private UUID parameterId;
    private GeospatialParameter parameter;

    @BeforeEach
    void setUp() {
        objects = mock(ManagePlatformObjectUseCase.class);
        parameters = mock(ParameterPersistencePort.class);
        measurements = mock(ParameterMeasurementPersistencePort.class);
        geoRules = mock(GeospatialRulePersistencePort.class);
        service = new V1ObjetGeoService(objects, parameters, measurements, geoRules);

        platformId = UUID.randomUUID();
        objectId = UUID.randomUUID();
        parameterId = UUID.randomUUID();
        parameter = GeospatialParameter.create(objectId, "Position", "0,0");
        parameterId = parameter.id();

        when(objects.getObject(platformId, objectId)).thenReturn(Optional.of(
                PlatformObject.create(platformId, "Camion", objectId)
        ));
        when(parameters.findAllByObjectIdAndType(eq(objectId), any())).thenReturn(List.of(parameter));
    }

    @Test
    void getPositionReturnsLatestGeospatialMeasurement() {
        Point point = point(11.5, 3.8);
        ParameterMeasurement latest = ParameterMeasurement.geospatial(parameterId, point, null, Instant.parse("2026-06-06T10:00:00Z"));
        when(measurements.findLatestByParameterId(parameterId)).thenReturn(Optional.of(latest));

        PositionObjetV1 position = service.getPosition(platformId, objectId, null);

        assertThat(position.objetId()).isEqualTo(objectId);
        assertThat(position.parametreId()).isEqualTo(parameterId);
        assertThat(position.mesure().position().coordinates()).containsExactly(11.5, 3.8);
    }

    @Test
    void getHistoriqueBuildsLineStringFromMeasurements() {
        Instant t1 = Instant.parse("2026-06-06T08:00:00Z");
        Instant t2 = Instant.parse("2026-06-06T09:00:00Z");
        when(measurements.findByParameterIdBetween(eq(parameterId), any(), any())).thenReturn(List.of(
                ParameterMeasurement.geospatial(parameterId, point(11.0, 3.0), null, t1),
                // GPS noise of an object standing still: not a move
                ParameterMeasurement.geospatial(parameterId, point(11.00002, 3.0), null, t1.plusSeconds(30)),
                ParameterMeasurement.geospatial(parameterId, point(11.1, 3.1), null, t2)
        ));

        HistoriqueTrajetV1 historique = service.getHistorique(
                platformId, objectId, null, t1, t2
        );

        assertThat(historique.ligne().coordinates()).hasSize(2);
        assertThat(historique.points()).hasSize(2);
    }

    @Test
    void computeEtaUsesRouteDestination() {
        Point current = point(11.0, 3.0);
        Instant now = Instant.parse("2026-06-06T10:00:00Z");
        when(measurements.findLatestByParameterId(parameterId)).thenReturn(Optional.of(
                ParameterMeasurement.geospatial(parameterId, current, null, now)
        ));
        when(measurements.findByParameterIdBetween(eq(parameterId), any(), any())).thenReturn(List.of(
                ParameterMeasurement.geospatial(parameterId, point(10.9, 3.0), null, now.minusSeconds(600)),
                ParameterMeasurement.geospatial(parameterId, current, null, now)
        ));
        LineString path = line(new Coordinate(11.0, 3.0), new Coordinate(11.2, 3.0), new Coordinate(11.5, 3.5));
        when(geoRules.findRouteByParameterId(parameterId)).thenReturn(Optional.of(
                PredefinedRoute.create(parameterId, "Entrepôt", path, 100, true)
        ));

        EstimationETAV1 eta = service.computeEta(platformId, objectId, null);

        double expectedAlong = GeoMath.haversineMeters(11.0, 3.0, 11.2, 3.0)
                + GeoMath.haversineMeters(11.2, 3.0, 11.5, 3.5);

        assertThat(eta.destination()).isEqualTo("Entrepôt");
        assertThat(eta.distanceRestanteMetres()).isCloseTo(
                expectedAlong,
                org.assertj.core.data.Offset.offset(expectedAlong * 0.02)
        );
        assertThat(eta.vitesseMoyenneKmh()).isGreaterThan(0);
        assertThat(eta.heureArriveeEstimee()).isAfter(now);
    }

    private static Point point(double lon, double lat) {
        return GF.createPoint(new Coordinate(lon, lat));
    }

    private static LineString line(Coordinate... coordinates) {
        return GF.createLineString(coordinates);
    }
}
