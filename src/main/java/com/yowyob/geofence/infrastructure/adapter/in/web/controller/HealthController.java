package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.HealthStatus;
import com.yowyob.geofence.domain.port.in.CheckHealthUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.HealthResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.mapper.HealthHttpStatusMapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.mapper.HealthResponseMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * REST controller exposing health check endpoints.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final CheckHealthUseCase check_health_use_case;

    /**
     * Creates the controller with the health check use case port.
     *
     * @param check_health_use_case primary port for health checks
     */
    public HealthController(CheckHealthUseCase check_health_use_case) {
        this.check_health_use_case = check_health_use_case;
    }

    /**
     * Returns the current application health status.
     *
     * @return reactive health response with HTTP status aligned to health state
     */
    @GetMapping("/health")
    public Mono<ResponseEntity<HealthResponse>> getHealth() {
        HealthStatus health_status = check_health_use_case.checkHealth();
        HealthResponse health_response = HealthResponseMapper.toResponse(health_status);

        return Mono.just(ResponseEntity
                .status(HealthHttpStatusMapper.toHttpStatus(health_status.state()))
                .body(health_response));
    }
}
