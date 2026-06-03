package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.GeospatialRuleConfiguration;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.domain.port.in.ManageGeospatialParameterRulesUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.support.GeoJsonConverter;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@WebFluxTest(GeospatialParameterRuleController.class)
@Import({GlobalExceptionHandler.class, GeoJsonConverter.class})
class GeospatialParameterRuleControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManageGeospatialParameterRulesUseCase useCase;

    private final GeometryFactory gf = new GeometryFactory(new PrecisionModel(), 4326);
    private final UUID platformId = UUID.randomUUID();
    private final UUID objectId = UUID.randomUUID();
    private final UUID parameterId = UUID.randomUUID();

    private String base() {
        return "/api/platforms/" + platformId + "/objects/" + objectId
                + "/parameters/" + parameterId + "/geospatial-rules";
    }

    private Point point() {
        return gf.createPoint(new Coordinate(11.5, 3.8));
    }

    private LineString line() {
        return gf.createLineString(new Coordinate[]{new Coordinate(0, 0), new Coordinate(1, 1)});
    }

    @Test
    void shouldSetCircleZone() {
        CircleZoneRule rule = CircleZoneRule.create(parameterId, point(), 500, ZoneRuleType.INTERDITE_SORTIE);
        when(useCase.setCircleZone(eq(platformId), eq(objectId), eq(parameterId), any(), anyInt(), eq(ZoneRuleType.INTERDITE_SORTIE)))
                .thenReturn(rule);

        webTestClient.put().uri(base() + "/circle")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"center\":{\"type\":\"Point\",\"coordinates\":[11.5,3.8]},\"radius_meters\":500,\"zone_rule_type\":\"INTERDITE_SORTIE\"}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.circle_zone.radius_meters").isEqualTo(500)
                .jsonPath("$.circle_zone.center.type").isEqualTo("Point");
    }

    @Test
    void shouldReturnBadRequestForInvalidGeometry() {
        webTestClient.put().uri(base() + "/circle")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"center\":{\"type\":\"LineString\",\"coordinates\":[[0,0],[1,1]]},\"radius_meters\":500,\"zone_rule_type\":\"INTERDITE_SORTIE\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("INVALID_RULE_CONFIGURATION");
    }

    @Test
    void shouldReturnBadRequestWhenCenterMissing() {
        webTestClient.put().uri(base() + "/circle")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"radius_meters\":500,\"zone_rule_type\":\"INTERDITE_SORTIE\"}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldSetRoute() {
        PredefinedRoute route = PredefinedRoute.create(parameterId, "Tour", line(), 50, true);
        when(useCase.setRoute(eq(platformId), eq(objectId), eq(parameterId), eq("Tour"), any(), anyInt(), anyBoolean()))
                .thenReturn(route);

        webTestClient.put().uri(base() + "/route")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Tour\",\"path\":{\"type\":\"LineString\",\"coordinates\":[[0,0],[1,1]]},\"tolerance_meters\":50}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.route.name").isEqualTo("Tour")
                .jsonPath("$.route.path.type").isEqualTo("LineString");
    }

    @Test
    void shouldGetEmptyConfiguration() {
        when(useCase.getRules(platformId, objectId, parameterId))
                .thenReturn(GeospatialRuleConfiguration.empty());

        webTestClient.get().uri(base())
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void shouldReturnBadRequestWhenInvalidRuleThrown() {
        when(useCase.setCircleZone(any(), any(), any(), any(), anyInt(), any()))
                .thenThrow(new InvalidRuleConfigurationException("bad radius"));

        webTestClient.put().uri(base() + "/circle")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"center\":{\"type\":\"Point\",\"coordinates\":[1,1]},\"radius_meters\":5,\"zone_rule_type\":\"INTERDITE_SORTIE\"}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldDeleteRoute() {
        webTestClient.delete().uri(base() + "/route")
                .exchange()
                .expectStatus().isNoContent();
    }
}
