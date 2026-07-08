package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.ParameterTypeMismatchException;
import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeospatialParameterRuleServiceTest {

    private final GeometryFactory gf = new GeometryFactory(new PrecisionModel(), 4326);

    private PlatformObjectPersistencePort objectPort;
    private ParameterPersistencePort parameterPort;
    private GeospatialRulePersistencePort rulePort;
    private GeospatialParameterRuleService service;

    private UUID platformId;
    private UUID objectId;
    private UUID parameterId;

    @BeforeEach
    void setUp() {
        objectPort = mock(PlatformObjectPersistencePort.class);
        parameterPort = mock(ParameterPersistencePort.class);
        rulePort = mock(GeospatialRulePersistencePort.class);
        service = new GeospatialParameterRuleService(
                new ParameterRuleSupport(objectPort, parameterPort), rulePort
        );

        platformId = UUID.randomUUID();
        objectId = UUID.randomUUID();
        parameterId = UUID.randomUUID();

        PlatformObject object = new PlatformObject(
                objectId, platformId, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        when(objectPort.findById(objectId)).thenReturn(Optional.of(object));
        GeospatialParameter param = new GeospatialParameter(parameterId, objectId, "loc", "{}", Instant.now(), Instant.now());
        when(parameterPort.findById(parameterId)).thenReturn(Optional.of(param));

        when(rulePort.saveCircle(any())).thenAnswer(inv -> inv.getArgument(0));
        when(rulePort.saveRoute(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Point point() {
        return gf.createPoint(new Coordinate(11.5, 3.8));
    }

    private LineString line() {
        return gf.createLineString(new Coordinate[]{new Coordinate(0, 0), new Coordinate(1, 1)});
    }

    @Test
    void shouldSetCircleZone() {
        CircleZoneRule rule = service.setCircleZone(platformId, objectId, parameterId, point(), 500, ZoneRuleType.INTERDITE_SORTIE);
        assertThat(rule.radiusMeters()).isEqualTo(500);
        verify(rulePort).deleteCircleByParameterId(parameterId);
    }

    @Test
    void shouldSetRoute() {
        PredefinedRoute route = service.setRoute(platformId, objectId, parameterId, "Tour", line(), 50, true);
        assertThat(route.name()).isEqualTo("Tour");
    }

    @Test
    void shouldDeleteCircle() {
        service.deleteCircleZone(platformId, objectId, parameterId);
        verify(rulePort).deleteCircleByParameterId(parameterId);
    }

    @Test
    void shouldRejectWhenParameterIsNotGeospatial() {
        NumericParameter numeric = new NumericParameter(parameterId, objectId, "n", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        when(parameterPort.findById(parameterId)).thenReturn(Optional.of(numeric));

        assertThatThrownBy(() -> service.setCircleZone(platformId, objectId, parameterId, point(), 100, ZoneRuleType.INTERDITE_SORTIE))
                .isInstanceOf(ParameterTypeMismatchException.class);
    }
}
