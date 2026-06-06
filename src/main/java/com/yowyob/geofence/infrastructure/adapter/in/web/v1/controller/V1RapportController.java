package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1RapportService;
import com.yowyob.geofence.application.service.V1ScheduledReportService;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RapportGenereV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RapportPlanifieV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Report generation endpoints for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/rapports")
public class V1RapportController {

    private final V1RapportService v1_rapport_service;
    private final V1ScheduledReportService v1_scheduled_report_service;

    public V1RapportController(
            V1RapportService v1_rapport_service,
            V1ScheduledReportService v1_scheduled_report_service
    ) {
        this.v1_rapport_service = v1_rapport_service;
        this.v1_scheduled_report_service = v1_scheduled_report_service;
    }

    @PostMapping("/generer")
    public Mono<ResponseEntity<RapportGenereV1>> generer(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        RapportGenereV1 rapport = v1_rapport_service.generer(
                authentication.user_id(),
                authentication.role(),
                authentication.platform_id(),
                body
        );
        return Mono.just(ResponseEntity.ok(rapport));
    }

    @GetMapping("/planifies")
    public Mono<ResponseEntity<List<RapportPlanifieV1>>> listScheduled(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return Mono.just(ResponseEntity.ok(
                v1_scheduled_report_service.listByUser(authentication.user_id())
        ));
    }

    @PostMapping("/planifies")
    public Mono<ResponseEntity<RapportPlanifieV1>> createScheduled(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        RapportPlanifieV1 report = v1_scheduled_report_service.create(authentication.user_id(), body);
        return Mono.just(ResponseEntity.status(HttpStatus.CREATED).body(report));
    }

    @PatchMapping("/planifies/{reportId}")
    public Mono<ResponseEntity<RapportPlanifieV1>> patchScheduled(
            ServerWebExchange exchange,
            @PathVariable UUID reportId,
            @RequestBody Map<String, Object> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        RapportPlanifieV1 report = v1_scheduled_report_service.update(
                authentication.user_id(), reportId, body
        );
        return Mono.just(ResponseEntity.ok(report));
    }

    @DeleteMapping("/planifies/{reportId}")
    public Mono<ResponseEntity<Void>> deleteScheduled(
            ServerWebExchange exchange,
            @PathVariable UUID reportId
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        v1_scheduled_report_service.delete(authentication.user_id(), reportId);
        return Mono.just(ResponseEntity.noContent().build());
    }
}
