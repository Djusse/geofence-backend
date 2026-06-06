package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AlerteV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponsePaginee;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Alerts endpoints for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/alertes")
public class V1AlerteController {

    private final ManageAlertsUseCase manage_alerts_use_case;
    private final V1PlatformContextService v1_platform_context_service;

    public V1AlerteController(
            ManageAlertsUseCase manage_alerts_use_case,
            V1PlatformContextService v1_platform_context_service
    ) {
        this.manage_alerts_use_case = manage_alerts_use_case;
        this.v1_platform_context_service = v1_platform_context_service;
    }

    @GetMapping
    public Mono<ResponseEntity<ReponsePaginee<AlerteV1>>> list(
            ServerWebExchange exchange,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limite
    ) {
        AlertFilter filter = buildFilter(exchange);
        int zero_based_page = Math.max(0, page - 1);
        List<AlerteV1> alertes = manage_alerts_use_case.list(filter, zero_based_page, limite).stream()
                .map(V1Mapper::toAlerte)
                .toList();
        long total = manage_alerts_use_case.summary(filter).total();
        ReponsePaginee<AlerteV1> response = new ReponsePaginee<>(
                alertes,
                total,
                page,
                limite,
                total == 0 ? 0 : (int) Math.ceil((double) total / Math.max(1, limite)),
                (long) page * limite < total,
                page > 1
        );
        return Mono.just(ResponseEntity.ok(response));
    }

    @GetMapping("/{alerteId}")
    public Mono<ResponseEntity<AlerteV1>> get(
            ServerWebExchange exchange,
            @PathVariable UUID alerteId
    ) {
        Alert alert = manage_alerts_use_case.get(alerteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alerte introuvable."));
        return Mono.just(ResponseEntity.ok(V1Mapper.toAlerte(alert)));
    }

    @PostMapping("/{alerteId}/marquer-lue")
    public Mono<ResponseEntity<AlerteV1>> markRead(
            ServerWebExchange exchange,
            @PathVariable UUID alerteId
    ) {
        Alert alert = manage_alerts_use_case.markRead(alerteId);
        return Mono.just(ResponseEntity.ok(V1Mapper.toAlerte(alert)));
    }

    @PostMapping("/{alerteId}/marquer-non-lue")
    public Mono<ResponseEntity<AlerteV1>> markUnread(
            ServerWebExchange exchange,
            @PathVariable UUID alerteId
    ) {
        Alert alert = manage_alerts_use_case.markUnread(alerteId);
        return Mono.just(ResponseEntity.ok(V1Mapper.toAlerte(alert)));
    }

    @PostMapping("/marquer-toutes-lues")
    public Mono<ResponseEntity<Void>> markAllRead(ServerWebExchange exchange) {
        manage_alerts_use_case.markAllRead(buildFilter(exchange));
        return Mono.just(ResponseEntity.noContent().build());
    }

    private AlertFilter buildFilter(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        UUID platform_id = v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
        UserRole owner_type = authentication.role();
        UUID owner_user_id = authentication.user_id();
        if (authentication.role() == UserRole.SUPER_ADMIN) {
            return new AlertFilter(null, null, null, null, null, null, null, null, null, null, null);
        }
        return new AlertFilter(
                platform_id, owner_user_id, owner_type, null, null,
                null, null, null, null, null, null
        );
    }
}
