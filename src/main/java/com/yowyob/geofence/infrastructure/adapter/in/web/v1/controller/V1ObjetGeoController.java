package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1ObjetGeoService;
import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.EstimationETAV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.HistoriqueTrajetV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PositionObjetV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Geospatial endpoints for monitored objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/objets/{objetId}")
public class V1ObjetGeoController {

    private final V1ObjetGeoService v1_objet_geo_service;
    private final V1PlatformContextService v1_platform_context_service;

    public V1ObjetGeoController(
            V1ObjetGeoService v1_objet_geo_service,
            V1PlatformContextService v1_platform_context_service
    ) {
        this.v1_objet_geo_service = v1_objet_geo_service;
        this.v1_platform_context_service = v1_platform_context_service;
    }

    @GetMapping("/position")
    public Mono<ResponseEntity<PositionObjetV1>> position(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestParam(required = false) UUID parametreId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        PositionObjetV1 position = v1_objet_geo_service.getPosition(platform_id, objetId, parametreId);
        return Mono.just(ResponseEntity.ok(position));
    }

    @GetMapping("/historique")
    public Mono<ResponseEntity<HistoriqueTrajetV1>> historique(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestParam(required = false) UUID parametreId,
            @RequestParam(required = false) String dateDebut,
            @RequestParam(required = false) String dateFin
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        Instant to = dateFin == null ? Instant.now() : Instant.parse(dateFin);
        Instant from = dateDebut == null ? to.minus(24, ChronoUnit.HOURS) : Instant.parse(dateDebut);
        HistoriqueTrajetV1 historique = v1_objet_geo_service.getHistorique(
                platform_id, objetId, parametreId, from, to
        );
        return Mono.just(ResponseEntity.ok(historique));
    }

    @GetMapping("/eta")
    public Mono<ResponseEntity<EstimationETAV1>> eta(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestParam(required = false) UUID parametreId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        EstimationETAV1 estimation = v1_objet_geo_service.computeEta(platform_id, objetId, parametreId);
        return Mono.just(ResponseEntity.ok(estimation));
    }

    private UUID resolvePlatformId(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
    }
}
