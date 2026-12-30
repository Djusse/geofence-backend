package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.RequestLanguage;
import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertStatus;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AlerteV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponsePaginee;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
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
            @RequestParam(defaultValue = "10") int limite,
            @RequestParam(required = false) UUID objetId,
            @RequestParam(required = false) UUID parametreId,
            @RequestParam(required = false) String severite,
            @RequestParam(required = false) Boolean estLue,
            @RequestParam(required = false) String dateDebut,
            @RequestParam(required = false) String dateFin
    ) {
        AlertFilter filter = buildFilter(exchange, objetId, parametreId, severite, estLue, dateDebut, dateFin);
        int zero_based_page = Math.max(0, page - 1);
        List<AlerteV1> alertes = manage_alerts_use_case.list(filter, zero_based_page, limite).stream()
                .map(alert -> toAlerte(exchange, alert))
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
        return Mono.just(ResponseEntity.ok(toAlerte(exchange, alert)));
    }

    @PatchMapping("/{alerteId}")
    public Mono<ResponseEntity<AlerteV1>> patch(
            ServerWebExchange exchange,
            @PathVariable UUID alerteId,
            @RequestBody Map<String, Object> body
    ) {
        Object est_lue = body.get("estLue");
        Alert alert;
        if (Boolean.TRUE.equals(est_lue)) {
            alert = manage_alerts_use_case.markRead(alerteId);
        } else if (Boolean.FALSE.equals(est_lue)) {
            alert = manage_alerts_use_case.markUnread(alerteId);
        } else {
            throw new IllegalArgumentException("estLue est requis.");
        }
        return Mono.just(ResponseEntity.ok(toAlerte(exchange, alert)));
    }

    @PostMapping("/{alerteId}/marquer-lue")
    public Mono<ResponseEntity<AlerteV1>> markRead(
            ServerWebExchange exchange,
            @PathVariable UUID alerteId
    ) {
        Alert alert = manage_alerts_use_case.markRead(alerteId);
        return Mono.just(ResponseEntity.ok(toAlerte(exchange, alert)));
    }

    @PostMapping("/{alerteId}/marquer-non-lue")
    public Mono<ResponseEntity<AlerteV1>> markUnread(
            ServerWebExchange exchange,
            @PathVariable UUID alerteId
    ) {
        Alert alert = manage_alerts_use_case.markUnread(alerteId);
        return Mono.just(ResponseEntity.ok(toAlerte(exchange, alert)));
    }

    @PostMapping("/marquer-toutes-lues")
    public Mono<ResponseEntity<Void>> markAllRead(ServerWebExchange exchange) {
        manage_alerts_use_case.markAllRead(buildFilter(exchange, null, null, null, null, null, null));
        return Mono.just(ResponseEntity.noContent().build());
    }

    @DeleteMapping("/{alerteId}")
    public Mono<ResponseEntity<Void>> delete(
            ServerWebExchange exchange,
            @PathVariable UUID alerteId
    ) {
        manage_alerts_use_case.delete(alerteId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    private AlertFilter buildFilter(
            ServerWebExchange exchange,
            UUID object_id,
            UUID parameter_id,
            String severite,
            Boolean est_lue,
            String date_debut,
            String date_fin
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        if (authentication.role() == UserRole.SUPER_ADMIN) {
            return new AlertFilter(
                    null, null, null, object_id, parameter_id,
                    toStatus(est_lue), null, toSeverity(severite), null,
                    parseInstant(date_debut), parseInstant(date_fin)
            );
        }
        UUID platform_id = v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
        // Do NOT filter by ownerType: the stored value may differ from the JWT role
        // (e.g. DEVELOPER vs INDIVIDUAL). platformId + ownerUserId is sufficient.
        return new AlertFilter(
                platform_id, authentication.user_id(), null,
                object_id, parameter_id, toStatus(est_lue), null, toSeverity(severite), null,
                parseInstant(date_debut), parseInstant(date_fin)
        );
    }


    private static AlertStatus toStatus(Boolean est_lue) {
        if (est_lue == null) {
            return null;
        }
        return est_lue ? AlertStatus.READ : AlertStatus.UNREAD;
    }

    private static Severity toSeverity(String severite) {
        if (severite == null || severite.isBlank()) {
            return null;
        }
        return V1Mapper.fromSeveriteV1(severite);
    }

    private static Instant parseInstant(String value) {
        return value == null || value.isBlank() ? null : Instant.parse(value);
    }

    /** Les messages sont enregistrés en français et traduits à la lecture. */
    private static AlerteV1 toAlerte(ServerWebExchange exchange, Alert alert) {
        AlerteV1 dto = V1Mapper.toAlerte(alert);
        return dto.withMessage(RequestLanguage.translate(exchange, dto.message()));
    }
}
