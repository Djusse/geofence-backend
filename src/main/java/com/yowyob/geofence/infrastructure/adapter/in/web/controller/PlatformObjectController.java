package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PlatformObjectSummary;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.CreatePlatformObjectRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.PlatformObjectResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.PlatformObjectSummaryResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.UpdatePlatformObjectRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for platform object management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@RestController
@RequestMapping("/api/platforms/{platformId}/objects")
public class PlatformObjectController {

    private final ManagePlatformObjectUseCase manage_platform_object_use_case;

    public PlatformObjectController(ManagePlatformObjectUseCase manage_platform_object_use_case) {
        this.manage_platform_object_use_case = manage_platform_object_use_case;
    }

    @PostMapping
    public Mono<ResponseEntity<PlatformObjectResponse>> registerObject(
            @PathVariable("platformId") UUID platform_id,
            @Valid @RequestBody CreatePlatformObjectRequest request
    ) {
        PlatformObject object = manage_platform_object_use_case.registerObject(
                platform_id,
                request.name(),
                request.externalIdentifier()
        );
        return Mono.just(ResponseEntity.ok(PlatformObjectResponse.fromDomain(object)));
    }

    @GetMapping
    public Mono<ResponseEntity<List<PlatformObjectResponse>>> listObjects(
            @PathVariable("platformId") UUID platform_id
    ) {
        List<PlatformObjectResponse> response = manage_platform_object_use_case.listObjects(platform_id).stream()
                .map(PlatformObjectResponse::fromDomain)
                .toList();
        return Mono.just(ResponseEntity.ok(response));
    }

    @GetMapping("/summary")
    public Mono<ResponseEntity<PlatformObjectSummaryResponse>> getObjectSummary(
            @PathVariable("platformId") UUID platform_id
    ) {
        PlatformObjectSummary summary = manage_platform_object_use_case.getObjectSummary(platform_id);
        return Mono.just(ResponseEntity.ok(PlatformObjectSummaryResponse.fromDomain(summary)));
    }

    @GetMapping("/by-identifier/{externalIdentifier}")
    public Mono<ResponseEntity<PlatformObjectResponse>> getObjectByExternalIdentifier(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("externalIdentifier") UUID external_identifier
    ) {
        return manage_platform_object_use_case.getObjectByExternalIdentifier(platform_id, external_identifier)
                .map(obj -> Mono.just(ResponseEntity.ok(PlatformObjectResponse.fromDomain(obj))))
                .orElseGet(() -> Mono.just(ResponseEntity.notFound().build()));
    }

    @GetMapping("/{objectId}")
    public Mono<ResponseEntity<PlatformObjectResponse>> getObject(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id
    ) {
        return manage_platform_object_use_case.getObject(platform_id, object_id)
                .map(obj -> Mono.just(ResponseEntity.ok(PlatformObjectResponse.fromDomain(obj))))
                .orElseGet(() -> Mono.just(ResponseEntity.notFound().build()));
    }

    @PutMapping("/{objectId}")
    public Mono<ResponseEntity<PlatformObjectResponse>> updateObject(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @Valid @RequestBody UpdatePlatformObjectRequest request
    ) {
        PlatformObject object = manage_platform_object_use_case.updateObject(platform_id, object_id, request.name());
        return Mono.just(ResponseEntity.ok(PlatformObjectResponse.fromDomain(object)));
    }

    @PutMapping("/{objectId}/activate")
    public Mono<ResponseEntity<PlatformObjectResponse>> activateObject(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id
    ) {
        PlatformObject object = manage_platform_object_use_case.activateObject(platform_id, object_id);
        return Mono.just(ResponseEntity.ok(PlatformObjectResponse.fromDomain(object)));
    }

    @PutMapping("/{objectId}/deactivate")
    public Mono<ResponseEntity<PlatformObjectResponse>> deactivateObject(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id
    ) {
        PlatformObject object = manage_platform_object_use_case.deactivateObject(platform_id, object_id);
        return Mono.just(ResponseEntity.ok(PlatformObjectResponse.fromDomain(object)));
    }

    @DeleteMapping("/{objectId}")
    public Mono<ResponseEntity<Void>> deleteObject(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id
    ) {
        manage_platform_object_use_case.deleteObject(platform_id, object_id);
        return Mono.just(ResponseEntity.noContent().build());
    }
}
