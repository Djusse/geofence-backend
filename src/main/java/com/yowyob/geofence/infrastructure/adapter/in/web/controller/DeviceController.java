package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.CreateDeviceRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.DeviceResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.UpdateDeviceRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
 * REST controller for device management on platform objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@RestController
@RequestMapping("/api/platforms/{platformId}/objects/{objectId}/devices")
public class DeviceController {

    private final ManageDeviceUseCase manage_device_use_case;

    public DeviceController(ManageDeviceUseCase manage_device_use_case) {
        this.manage_device_use_case = manage_device_use_case;
    }

    /**
     * Registers the single device carried by the object.
     *
     * <p>An absent {@code typeAppareil} falls back on {@code mobile_app}. An
     * unknown value is rejected before it reaches the persistence layer.</p>
     */
    @PostMapping
    public Mono<ResponseEntity<DeviceResponse>> registerDevice(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @Valid @RequestBody CreateDeviceRequest request
    ) {
        DeviceType type = request.typeAppareil() == null
                ? DeviceType.defaultType()
                : DeviceType.parse(request.typeAppareil());
        Device device = manage_device_use_case.registerDevice(
                platform_id,
                object_id,
                request.name(),
                type,
                request.transmissionIntervalSeconds()
        );
        return Mono.just(ResponseEntity.ok(DeviceResponse.fromDomain(device)));
    }

    @GetMapping
    public Mono<ResponseEntity<List<DeviceResponse>>> listDevices(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id
    ) {
        List<DeviceResponse> response = manage_device_use_case.listDevices(platform_id, object_id).stream()
                .map(DeviceResponse::fromDomain)
                .toList();
        return Mono.just(ResponseEntity.ok(response));
    }

    @GetMapping("/{deviceId}")
    public Mono<ResponseEntity<DeviceResponse>> getDevice(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("deviceId") UUID device_id
    ) {
        return manage_device_use_case.getDevice(platform_id, object_id, device_id)
                .map(device -> Mono.just(ResponseEntity.ok(DeviceResponse.fromDomain(device))))
                .orElseGet(() -> Mono.just(ResponseEntity.notFound().build()));
    }

    @PutMapping("/{deviceId}")
    public Mono<ResponseEntity<DeviceResponse>> updateDevice(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("deviceId") UUID device_id,
            @Valid @RequestBody UpdateDeviceRequest request
    ) {
        Device device = manage_device_use_case.updateDevice(platform_id, object_id, device_id, request.name());
        return Mono.just(ResponseEntity.ok(DeviceResponse.fromDomain(device)));
    }

    @PutMapping("/{deviceId}/activate")
    public Mono<ResponseEntity<DeviceResponse>> activateDevice(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("deviceId") UUID device_id
    ) {
        Device device = manage_device_use_case.activateDevice(platform_id, object_id, device_id);
        return Mono.just(ResponseEntity.ok(DeviceResponse.fromDomain(device)));
    }

    @PutMapping("/{deviceId}/deactivate")
    public Mono<ResponseEntity<DeviceResponse>> deactivateDevice(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("deviceId") UUID device_id
    ) {
        Device device = manage_device_use_case.deactivateDevice(platform_id, object_id, device_id);
        return Mono.just(ResponseEntity.ok(DeviceResponse.fromDomain(device)));
    }
}
