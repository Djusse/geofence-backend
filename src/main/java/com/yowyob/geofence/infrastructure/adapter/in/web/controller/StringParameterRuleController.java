package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.port.in.ManageStringParameterRulesUseCase;
import com.yowyob.geofence.domain.port.in.ManageStringParameterRulesUseCase.PossibleValueInput;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.CreatePossibleValueRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.PossibleValueResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.ReplacePossibleValuesRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.UpdatePossibleValueRequest;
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
 * REST controller for STRING parameter rules (possible values).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@RestController
@RequestMapping("/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}/possible-values")
public class StringParameterRuleController {

    private final ManageStringParameterRulesUseCase use_case;

    public StringParameterRuleController(ManageStringParameterRulesUseCase use_case) {
        this.use_case = use_case;
    }

    @GetMapping
    public Mono<ResponseEntity<List<PossibleValueResponse>>> list(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId
    ) {
        List<PossibleValueResponse> response = use_case
                .listPossibleValues(platformId, objectId, parameterId).stream()
                .map(PossibleValueResponse::fromDomain)
                .toList();
        return Mono.just(ResponseEntity.ok(response));
    }

    @PostMapping
    public Mono<ResponseEntity<PossibleValueResponse>> add(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @Valid @RequestBody CreatePossibleValueRequest request
    ) {
        var created = use_case.addPossibleValue(
                platformId, objectId, parameterId, request.value(), request.triggersAlertOrFalse()
        );
        return Mono.just(ResponseEntity.ok(PossibleValueResponse.fromDomain(created)));
    }

    @PutMapping
    public Mono<ResponseEntity<List<PossibleValueResponse>>> replace(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @Valid @RequestBody ReplacePossibleValuesRequest request
    ) {
        List<PossibleValueInput> inputs = request.values().stream()
                .map(i -> new PossibleValueInput(i.value(), i.triggersAlertOrFalse()))
                .toList();
        List<PossibleValueResponse> response = use_case
                .replacePossibleValues(platformId, objectId, parameterId, inputs).stream()
                .map(PossibleValueResponse::fromDomain)
                .toList();
        return Mono.just(ResponseEntity.ok(response));
    }

    @PutMapping("/{valueId}")
    public Mono<ResponseEntity<PossibleValueResponse>> update(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @PathVariable("valueId") UUID valueId,
            @RequestBody UpdatePossibleValueRequest request
    ) {
        var updated = use_case.updatePossibleValue(
                platformId, objectId, parameterId, valueId, request.value(), request.triggersAlert()
        );
        return Mono.just(ResponseEntity.ok(PossibleValueResponse.fromDomain(updated)));
    }

    @DeleteMapping("/{valueId}")
    public Mono<ResponseEntity<Void>> delete(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @PathVariable("valueId") UUID valueId
    ) {
        use_case.deletePossibleValue(platformId, objectId, parameterId, valueId);
        return Mono.just(ResponseEntity.noContent().build());
    }
}
