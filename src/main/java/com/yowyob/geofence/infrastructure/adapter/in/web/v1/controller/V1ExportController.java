package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1ExportService;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ResultatExportV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Data export endpoints for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/export")
public class V1ExportController {

    private final V1ExportService v1_export_service;

    public V1ExportController(V1ExportService v1_export_service) {
        this.v1_export_service = v1_export_service;
    }

    @PostMapping("/mesures")
    public Mono<ResponseEntity<ResultatExportV1>> exportMesures(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        ResultatExportV1 result = v1_export_service.exportMesures(
                authentication.user_id(),
                authentication.role(),
                authentication.platform_id(),
                body
        );
        return Mono.just(ResponseEntity.ok(result));
    }
}
