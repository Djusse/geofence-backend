package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.GeospatialRuleConfiguration;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.port.in.ManageGeospatialParameterRulesUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.CircleZoneRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.GeospatialRuleResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.PolygonZoneRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.RouteRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.support.GeoJsonConverter;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for GEOSPATIAL parameter rules (circle zone, polygon zone, predefined route).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@RestController
@RequestMapping("/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}/geospatial-rules")
public class GeospatialParameterRuleController {

    private final ManageGeospatialParameterRulesUseCase use_case;
    private final GeoJsonConverter geoJson;

    public GeospatialParameterRuleController(
            ManageGeospatialParameterRulesUseCase use_case,
            GeoJsonConverter geoJson
    ) {
        this.use_case = use_case;
        this.geoJson = geoJson;
    }

    @GetMapping
    public Mono<ResponseEntity<GeospatialRuleResponse>> getRules(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId
    ) {
        GeospatialRuleConfiguration config = use_case.getRules(platformId, objectId, parameterId);
        return Mono.just(ResponseEntity.ok(toResponse(config)));
    }

    @PutMapping("/circle")
    public Mono<ResponseEntity<GeospatialRuleResponse>> setCircle(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @Valid @RequestBody CircleZoneRequest request
    ) {
        CircleZoneRule rule = use_case.setCircleZone(
                platformId, objectId, parameterId,
                geoJson.readPoint(request.center()), request.radiusMeters(), request.zoneRuleType()
        );
        return Mono.just(ResponseEntity.ok(new GeospatialRuleResponse(toCircle(rule), null, null)));
    }

    @PutMapping("/polygon")
    public Mono<ResponseEntity<GeospatialRuleResponse>> setPolygon(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @Valid @RequestBody PolygonZoneRequest request
    ) {
        PolygonZoneRule rule = use_case.setPolygonZone(
                platformId, objectId, parameterId,
                geoJson.readPolygon(request.area()), request.zoneRuleType()
        );
        return Mono.just(ResponseEntity.ok(new GeospatialRuleResponse(null, toPolygon(rule), null)));
    }

    @PutMapping("/route")
    public Mono<ResponseEntity<GeospatialRuleResponse>> setRoute(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @Valid @RequestBody RouteRequest request
    ) {
        PredefinedRoute rule = use_case.setRoute(
                platformId, objectId, parameterId,
                request.name(), geoJson.readLineString(request.path()),
                request.toleranceMeters(), request.activeOrTrue()
        );
        return Mono.just(ResponseEntity.ok(new GeospatialRuleResponse(null, null, toRoute(rule))));
    }

    @DeleteMapping("/circle")
    public Mono<ResponseEntity<Void>> deleteCircle(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId
    ) {
        use_case.deleteCircleZone(platformId, objectId, parameterId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    @DeleteMapping("/polygon")
    public Mono<ResponseEntity<Void>> deletePolygon(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId
    ) {
        use_case.deletePolygonZone(platformId, objectId, parameterId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    @DeleteMapping("/route")
    public Mono<ResponseEntity<Void>> deleteRoute(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId
    ) {
        use_case.deleteRoute(platformId, objectId, parameterId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    private GeospatialRuleResponse toResponse(GeospatialRuleConfiguration config) {
        return new GeospatialRuleResponse(
                config.circleZone() != null ? toCircle(config.circleZone()) : null,
                config.polygonZone() != null ? toPolygon(config.polygonZone()) : null,
                config.route() != null ? toRoute(config.route()) : null
        );
    }

    private GeospatialRuleResponse.Circle toCircle(CircleZoneRule rule) {
        return new GeospatialRuleResponse.Circle(
                rule.id(), geoJson.toMap(rule.center()), rule.radiusMeters(), rule.zoneRuleType().name()
        );
    }

    private GeospatialRuleResponse.PolygonZone toPolygon(PolygonZoneRule rule) {
        return new GeospatialRuleResponse.PolygonZone(
                rule.id(), geoJson.toMap(rule.area()), rule.zoneRuleType().name()
        );
    }

    private GeospatialRuleResponse.Route toRoute(PredefinedRoute rule) {
        return new GeospatialRuleResponse.Route(
                rule.id(), rule.name(), geoJson.toMap(rule.path()), rule.toleranceMeters(), rule.active()
        );
    }
}
