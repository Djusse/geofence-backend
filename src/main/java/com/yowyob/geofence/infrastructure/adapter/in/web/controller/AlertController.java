package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.AlertNotFoundException;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertStatus;
import com.yowyob.geofence.domain.model.NotificationChannel;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.AlertResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.AlertSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for consuming alerts: filtered listing, scoped routes, counters and
 * read/unread lifecycle management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@RestController
public class AlertController {

    private final ManageAlertsUseCase use_case;

    public AlertController(ManageAlertsUseCase use_case) {
        this.use_case = use_case;
    }

    @GetMapping("/api/alerts")
    public Mono<ResponseEntity<List<AlertResponse>>> list(
            @RequestParam(required = false) UUID platformId,
            @RequestParam(required = false) UUID ownerUserId,
            @RequestParam(required = false) UserRole ownerType,
            @RequestParam(required = false) UUID objectId,
            @RequestParam(required = false) UUID parameterId,
            @RequestParam(required = false) AlertStatus status,
            @RequestParam(required = false) RuleType ruleType,
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) NotificationChannel channel,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        AlertFilter filter = new AlertFilter(
                platformId, ownerUserId, ownerType, objectId, parameterId,
                status, ruleType, severity, channel, parseInstant(from), parseInstant(to)
        );
        return Mono.just(ResponseEntity.ok(toResponses(filter, page, size)));
    }

    @GetMapping("/api/alerts/summary")
    public Mono<ResponseEntity<AlertSummaryResponse>> summary(
            @RequestParam(required = false) UUID platformId,
            @RequestParam(required = false) UUID ownerUserId,
            @RequestParam(required = false) UserRole ownerType,
            @RequestParam(required = false) UUID objectId,
            @RequestParam(required = false) UUID parameterId,
            @RequestParam(required = false) RuleType ruleType,
            @RequestParam(required = false) Severity severity
    ) {
        AlertFilter filter = new AlertFilter(
                platformId, ownerUserId, ownerType, objectId, parameterId,
                null, ruleType, severity, null, null, null
        );
        return Mono.just(ResponseEntity.ok(AlertSummaryResponse.fromDomain(use_case.summary(filter))));
    }

    @GetMapping("/api/alerts/{alertId}")
    public Mono<ResponseEntity<AlertResponse>> get(@PathVariable UUID alertId) {
        return Mono.just(use_case.get(alertId)
                .map(a -> ResponseEntity.ok(AlertResponse.fromDomain(a)))
                .orElseThrow(() -> new AlertNotFoundException("Alert not found: " + alertId)));
    }

    @PostMapping("/api/alerts/{alertId}/read")
    public Mono<ResponseEntity<AlertResponse>> markRead(@PathVariable UUID alertId) {
        return Mono.just(ResponseEntity.ok(AlertResponse.fromDomain(use_case.markRead(alertId))));
    }

    @PostMapping("/api/alerts/{alertId}/unread")
    public Mono<ResponseEntity<AlertResponse>> markUnread(@PathVariable UUID alertId) {
        return Mono.just(ResponseEntity.ok(AlertResponse.fromDomain(use_case.markUnread(alertId))));
    }

    @PostMapping("/api/alerts/read-all")
    public Mono<ResponseEntity<Map<String, Long>>> markAllRead(
            @RequestParam(required = false) UUID platformId,
            @RequestParam(required = false) UUID ownerUserId,
            @RequestParam(required = false) UserRole ownerType,
            @RequestParam(required = false) UUID objectId,
            @RequestParam(required = false) UUID parameterId
    ) {
        AlertFilter filter = new AlertFilter(
                platformId, ownerUserId, ownerType, objectId, parameterId,
                null, null, null, null, null, null
        );
        long updated = use_case.markAllRead(filter);
        return Mono.just(ResponseEntity.ok(Map.of("updated", updated)));
    }

    @DeleteMapping("/api/alerts/{alertId}")
    public Mono<ResponseEntity<Void>> delete(@PathVariable UUID alertId) {
        use_case.delete(alertId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    // --- Scoped convenience routes -----------------------------------------

    @GetMapping("/api/platforms/{platformId}/alerts")
    public Mono<ResponseEntity<List<AlertResponse>>> byPlatform(
            @PathVariable UUID platformId,
            @RequestParam(required = false) AlertStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        AlertFilter filter = new AlertFilter(
                platformId, null, null, null, null, status, null, null, null, null, null
        );
        return Mono.just(ResponseEntity.ok(toResponses(filter, page, size)));
    }

    @GetMapping("/api/developers/{developerId}/alerts")
    public Mono<ResponseEntity<List<AlertResponse>>> byDeveloper(
            @PathVariable UUID developerId,
            @RequestParam(required = false) AlertStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        AlertFilter filter = new AlertFilter(
                null, developerId, UserRole.DEVELOPER, null, null, status, null, null, null, null, null
        );
        return Mono.just(ResponseEntity.ok(toResponses(filter, page, size)));
    }

    @GetMapping("/api/individuals/{individualId}/alerts")
    public Mono<ResponseEntity<List<AlertResponse>>> byIndividual(
            @PathVariable UUID individualId,
            @RequestParam(required = false) AlertStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        AlertFilter filter = new AlertFilter(
                null, individualId, UserRole.INDIVIDUAL, null, null, status, null, null, null, null, null
        );
        return Mono.just(ResponseEntity.ok(toResponses(filter, page, size)));
    }

    private List<AlertResponse> toResponses(AlertFilter filter, int page, int size) {
        return use_case.list(filter, page, size).stream().map(AlertResponse::fromDomain).toList();
    }

    private Instant parseInstant(String value) {
        return value == null || value.isBlank() ? null : Instant.parse(value);
    }
}
