package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformSummary;
import com.yowyob.geofence.domain.model.WebhookPingResult;
import com.yowyob.geofence.domain.port.in.CreatePlatformUseCase;
import com.yowyob.geofence.domain.port.in.GetPlatformSummaryUseCase;
import com.yowyob.geofence.domain.port.in.GetPlatformUseCase;
import com.yowyob.geofence.domain.port.in.ManageWebhookUseCase;
import com.yowyob.geofence.domain.port.in.UpdatePlatformUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.ConfigureWebhookRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.CreatePlatformRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.PlatformResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.PlatformSummaryResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.UpdatePlatformRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * REST controller exposing endpoints for managing platforms and webhooks.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@RestController
@RequestMapping("/api")
public class PlatformController {

    private final CreatePlatformUseCase create_platform_use_case;
    private final UpdatePlatformUseCase update_platform_use_case;
    private final GetPlatformUseCase get_platform_use_case;
    private final ManageWebhookUseCase manage_webhook_use_case;
    private final GetPlatformSummaryUseCase get_platform_summary_use_case;

    public PlatformController(
            CreatePlatformUseCase create_platform_use_case,
            UpdatePlatformUseCase update_platform_use_case,
            GetPlatformUseCase get_platform_use_case,
            ManageWebhookUseCase manage_webhook_use_case,
            GetPlatformSummaryUseCase get_platform_summary_use_case
    ) {
        this.create_platform_use_case = create_platform_use_case;
        this.update_platform_use_case = update_platform_use_case;
        this.get_platform_use_case = get_platform_use_case;
        this.manage_webhook_use_case = manage_webhook_use_case;
        this.get_platform_summary_use_case = get_platform_summary_use_case;
    }

    @PostMapping("/platforms")
    public Mono<ResponseEntity<PlatformResponse>> createPlatform(
            @Valid @RequestBody CreatePlatformRequest request
    ) {
        Platform platform = create_platform_use_case.createPlatform(
                request.developerId(),
                request.name(),
                request.description()
        );
        return Mono.just(ResponseEntity.ok(PlatformResponse.fromDomain(platform)));
    }

    @PutMapping("/platforms/{id}")
    public Mono<ResponseEntity<PlatformResponse>> updatePlatform(
            @PathVariable("id") UUID id,
            @RequestBody UpdatePlatformRequest request
    ) {
        Platform platform = update_platform_use_case.updatePlatform(id, request.description());
        return Mono.just(ResponseEntity.ok(PlatformResponse.fromDomain(platform)));
    }

    @PutMapping("/platforms/{id}/activate")
    public Mono<ResponseEntity<PlatformResponse>> activatePlatform(
            @PathVariable("id") UUID id
    ) {
        Platform platform = update_platform_use_case.activatePlatform(id);
        return Mono.just(ResponseEntity.ok(PlatformResponse.fromDomain(platform)));
    }

    @PutMapping("/platforms/{id}/deactivate")
    public Mono<ResponseEntity<PlatformResponse>> deactivatePlatform(
            @PathVariable("id") UUID id
    ) {
        Platform platform = update_platform_use_case.deactivatePlatform(id);
        return Mono.just(ResponseEntity.ok(PlatformResponse.fromDomain(platform)));
    }

    @GetMapping("/platforms/{id}")
    public Mono<ResponseEntity<PlatformResponse>> getPlatform(
            @PathVariable("id") UUID id
    ) {
        return get_platform_use_case.getPlatform(id)
                .map(p -> Mono.just(ResponseEntity.ok(PlatformResponse.fromDomain(p))))
                .orElseGet(() -> Mono.just(ResponseEntity.notFound().build()));
    }

    @GetMapping("/platforms")
    public Mono<ResponseEntity<List<PlatformResponse>>> getPlatforms(
            @RequestParam(value = "developer_id", required = false) UUID developer_id
    ) {
        List<Platform> platforms;
        if (developer_id != null) {
            platforms = get_platform_use_case.getPlatformsByDeveloper(developer_id);
        } else {
            platforms = get_platform_use_case.getAllPlatforms();
        }
        List<PlatformResponse> response = platforms.stream()
                .map(PlatformResponse::fromDomain)
                .toList();
        return Mono.just(ResponseEntity.ok(response));
    }

    @PostMapping("/platforms/{id}/webhook")
    public Mono<ResponseEntity<PlatformResponse>> configureWebhook(
            @PathVariable("id") UUID id,
            @Valid @RequestBody ConfigureWebhookRequest request
    ) {
        Platform platform = manage_webhook_use_case.configureWebhook(id, request.url(), request.secret());
        return Mono.just(ResponseEntity.ok(PlatformResponse.fromDomain(platform)));
    }

    @PutMapping("/platforms/{id}/webhook/toggle")
    public Mono<ResponseEntity<PlatformResponse>> toggleWebhook(
            @PathVariable("id") UUID id,
            @RequestParam("active") boolean active
    ) {
        Platform platform = manage_webhook_use_case.toggleWebhook(id, active);
        return Mono.just(ResponseEntity.ok(PlatformResponse.fromDomain(platform)));
    }

    @PostMapping("/platforms/{id}/webhook/secret")
    public Mono<ResponseEntity<PlatformResponse>> regenerateWebhookSecret(
            @PathVariable("id") UUID id
    ) {
        Platform platform = manage_webhook_use_case.regenerateWebhookSecret(id);
        return Mono.just(ResponseEntity.ok(PlatformResponse.fromDomain(platform)));
    }

    @PostMapping("/platforms/{id}/webhook/ping")
    public Mono<WebhookPingResult> pingWebhook(
            @PathVariable("id") UUID id
    ) {
        return manage_webhook_use_case.pingWebhook(id);
    }

    @GetMapping("/developers/{developerId}/platforms/summary")
    public Mono<ResponseEntity<PlatformSummaryResponse>> getPlatformSummary(
            @PathVariable("developerId") UUID developerId
    ) {
        PlatformSummary summary = get_platform_summary_use_case.getPlatformSummary(developerId);
        return Mono.just(ResponseEntity.ok(PlatformSummaryResponse.fromDomain(summary)));
    }
}
