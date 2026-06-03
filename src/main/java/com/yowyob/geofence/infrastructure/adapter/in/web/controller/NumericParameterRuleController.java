package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.port.in.ManageNumericParameterRulesUseCase;
import com.yowyob.geofence.domain.port.in.ManageNumericParameterRulesUseCase.TimeSlotInput;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.DynamicThresholdRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.NumericRuleResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.SimpleThresholdRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.TrendRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for NUMERIC parameter rules.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@RestController
@RequestMapping("/api/platforms/{platformId}/objects/{objectId}/parameters/{parameterId}/numeric-rules")
public class NumericParameterRuleController {

    private final ManageNumericParameterRulesUseCase use_case;

    public NumericParameterRuleController(ManageNumericParameterRulesUseCase use_case) {
        this.use_case = use_case;
    }

    @GetMapping
    public Mono<ResponseEntity<NumericRuleResponse>> getRules(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId
    ) {
        var config = use_case.getRules(platformId, objectId, parameterId);
        return Mono.just(ResponseEntity.ok(NumericRuleResponse.fromConfiguration(config)));
    }

    @PutMapping("/simple")
    public Mono<ResponseEntity<NumericRuleResponse>> setSimple(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @Valid @RequestBody SimpleThresholdRequest request
    ) {
        var rule = use_case.setSimpleThreshold(
                platformId, objectId, parameterId,
                request.minThreshold(), request.maxThreshold(),
                request.alertIfBelowOrFalse(), request.alertIfAboveOrFalse()
        );
        return Mono.just(ResponseEntity.ok(
                new NumericRuleResponse("SIMPLE", NumericRuleResponse.fromSimple(rule), null, null)
        ));
    }

    @PutMapping("/dynamic")
    public Mono<ResponseEntity<NumericRuleResponse>> setDynamic(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @Valid @RequestBody DynamicThresholdRequest request
    ) {
        List<TimeSlotInput> slots = request.timeSlots().stream()
                .map(s -> new TimeSlotInput(
                        s.startTime(), s.endTime(), s.minThreshold(), s.maxThreshold(),
                        s.alertIfBelowOrFalse(), s.alertIfAboveOrFalse()
                ))
                .toList();
        var rule = use_case.setDynamicThreshold(platformId, objectId, parameterId, slots);
        return Mono.just(ResponseEntity.ok(
                new NumericRuleResponse("DYNAMIC", null, NumericRuleResponse.fromDynamic(rule), null)
        ));
    }

    @PutMapping("/trend")
    public Mono<ResponseEntity<NumericRuleResponse>> setTrend(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId,
            @Valid @RequestBody TrendRequest request
    ) {
        var rule = use_case.setTrend(
                platformId, objectId, parameterId,
                request.trendType(), request.percentage(), request.durationMinutes()
        );
        return Mono.just(ResponseEntity.ok(
                new NumericRuleResponse("TREND", null, null, NumericRuleResponse.fromTrend(rule))
        ));
    }

    @DeleteMapping
    public Mono<ResponseEntity<Void>> clear(
            @PathVariable("platformId") UUID platformId,
            @PathVariable("objectId") UUID objectId,
            @PathVariable("parameterId") UUID parameterId
    ) {
        use_case.clearRules(platformId, objectId, parameterId);
        return Mono.just(ResponseEntity.noContent().build());
    }
}
