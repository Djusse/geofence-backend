package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.CreateNumericParameterRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.CreateParameterRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.ParameterResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.UpdateParameterNameRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.UpdateParameterValueRequest;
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
 * REST controller for object parameter management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@RestController
@RequestMapping("/api/platforms/{platformId}/objects/{objectId}/parameters")
public class ParameterController {

    private final ManageParameterUseCase manage_parameter_use_case;

    public ParameterController(ManageParameterUseCase manage_parameter_use_case) {
        this.manage_parameter_use_case = manage_parameter_use_case;
    }

    @PostMapping("/numeric")
    public Mono<ResponseEntity<ParameterResponse>> createNumericParameter(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @Valid @RequestBody CreateNumericParameterRequest request
    ) {
        ObjectParameter parameter = manage_parameter_use_case.createNumericParameter(
                platform_id, object_id, request.name(), request.lastValue(), request.storagePrecision()
        );
        return Mono.just(ResponseEntity.ok(ParameterResponse.fromDomain(parameter)));
    }

    @PostMapping("/string")
    public Mono<ResponseEntity<ParameterResponse>> createStringParameter(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @Valid @RequestBody CreateParameterRequest request
    ) {
        ObjectParameter parameter = manage_parameter_use_case.createStringParameter(
                platform_id, object_id, request.name(), request.lastValue()
        );
        return Mono.just(ResponseEntity.ok(ParameterResponse.fromDomain(parameter)));
    }

    @PostMapping("/geospatial")
    public Mono<ResponseEntity<ParameterResponse>> createGeospatialParameter(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @Valid @RequestBody CreateParameterRequest request
    ) {
        ObjectParameter parameter = manage_parameter_use_case.createGeospatialParameter(
                platform_id, object_id, request.name(), request.lastValue()
        );
        return Mono.just(ResponseEntity.ok(ParameterResponse.fromDomain(parameter)));
    }

    @GetMapping
    public Mono<ResponseEntity<List<ParameterResponse>>> listParameters(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @RequestParam(value = "type", required = false) ParameterType type
    ) {
        List<ParameterResponse> response = manage_parameter_use_case
                .listParameters(platform_id, object_id, type).stream()
                .map(ParameterResponse::fromDomain)
                .toList();
        return Mono.just(ResponseEntity.ok(response));
    }

    @GetMapping("/{parameterId}")
    public Mono<ResponseEntity<ParameterResponse>> getParameter(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("parameterId") UUID parameter_id
    ) {
        return manage_parameter_use_case.getParameter(platform_id, object_id, parameter_id)
                .map(param -> Mono.just(ResponseEntity.ok(ParameterResponse.fromDomain(param))))
                .orElseGet(() -> Mono.just(ResponseEntity.notFound().build()));
    }

    @PutMapping("/{parameterId}/name")
    public Mono<ResponseEntity<ParameterResponse>> updateParameterName(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("parameterId") UUID parameter_id,
            @Valid @RequestBody UpdateParameterNameRequest request
    ) {
        ObjectParameter parameter = manage_parameter_use_case.updateParameterName(
                platform_id, object_id, parameter_id, request.name()
        );
        return Mono.just(ResponseEntity.ok(ParameterResponse.fromDomain(parameter)));
    }

    @PutMapping("/{parameterId}/value")
    public Mono<ResponseEntity<ParameterResponse>> updateParameterValue(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("parameterId") UUID parameter_id,
            @Valid @RequestBody UpdateParameterValueRequest request
    ) {
        ObjectParameter parameter = manage_parameter_use_case.updateParameterValue(
                platform_id, object_id, parameter_id, request.lastValue()
        );
        return Mono.just(ResponseEntity.ok(ParameterResponse.fromDomain(parameter)));
    }
}
