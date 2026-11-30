package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import com.yowyob.geofence.domain.port.in.ManageMobileConfigTokenUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.in.MobileConfigTokenIssued;
import com.yowyob.geofence.domain.port.in.RegenerateDeviceApiKeyUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AppareilV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.JetonConfigMobileV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Device endpoints nested under monitored objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/objets/{objetId}/appareil")
public class V1AppareilController {

    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ManageDeviceUseCase manage_device_use_case;
    private final RegenerateDeviceApiKeyUseCase regenerate_device_api_key_use_case;
    private final ManageMobileConfigTokenUseCase manage_mobile_config_token_use_case;
    private final V1PlatformContextService v1_platform_context_service;

    public V1AppareilController(
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ManageDeviceUseCase manage_device_use_case,
            RegenerateDeviceApiKeyUseCase regenerate_device_api_key_use_case,
            ManageMobileConfigTokenUseCase manage_mobile_config_token_use_case,
            V1PlatformContextService v1_platform_context_service
    ) {
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.manage_device_use_case = manage_device_use_case;
        this.regenerate_device_api_key_use_case = regenerate_device_api_key_use_case;
        this.manage_mobile_config_token_use_case = manage_mobile_config_token_use_case;
        this.v1_platform_context_service = v1_platform_context_service;
    }

    @GetMapping
    public Mono<ResponseEntity<AppareilV1>> getDevice(
            ServerWebExchange exchange,
            @PathVariable UUID objetId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        List<Device> devices = manage_device_use_case.listDevices(platform_id, objetId);
        if (devices.isEmpty()) {
            return Mono.just(ResponseEntity.notFound().build());
        }
        return Mono.just(ResponseEntity.ok(V1Mapper.toAppareil(devices.get(0))));
    }

    @PostMapping("/regenerer-cle")
    public Mono<ResponseEntity<AppareilV1>> regenerateApiKey(
            ServerWebExchange exchange,
            @PathVariable UUID objetId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        Device device = manage_device_use_case.listDevices(platform_id, objetId).stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appareil introuvable."));
        Device updated = regenerate_device_api_key_use_case.regenerateApiKey(platform_id, objetId, device.id());
        return Mono.just(ResponseEntity.ok(V1Mapper.toAppareil(updated)));
    }

    /**
     * Mints a pairing token whose short URL goes into the mobile QR code (L8.3).
     *
     * <p>The QR stops carrying the configuration itself: a payload with many
     * parameters exceeded QR density and silently lost both the mappings and the
     * device interval. The response contains the URL to encode plus the raw token,
     * returned once and never retrievable again.</p>
     *
     * @param validiteJours optional lifetime in days; clamped into the supported
     *                      window and defaulted to the configured value
     */
    @PostMapping("/qr-token")
    public Mono<ResponseEntity<JetonConfigMobileV1>> issueQrToken(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestParam(name = "validiteJours", required = false) Integer validiteJours
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);

        Device device = manage_device_use_case.listDevices(platform_id, objetId).stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appareil introuvable."));

        Duration validity = validiteJours == null ? null : Duration.ofDays(validiteJours);
        MobileConfigTokenIssued issued = manage_mobile_config_token_use_case.issueToken(
                platform_id, objetId, device.id(), validity, authentication.user_id()
        );
        return Mono.just(ResponseEntity.ok(JetonConfigMobileV1.fromDomain(issued)));
    }

    /**
     * Updates the device settings for an object : device type and/or transmission
     * interval.
     *
     * <p>Two use cases are covered by this single endpoint:</p>
     * <ul>
     *   <li>Switching from {@code mobile_app} to {@code hardware_sensor} (or back)
     *       — the user chose a physical device after initially picking the mobile
     *       app, or the reverse.</li>
     *   <li>Changing the transmission interval for a mobile device — the new value
     *       is reflected in the next QR token so the app adopts it on the next
     *       scan.</li>
     * </ul>
     *
     * <p>Body (all fields optional, at least one required):</p>
     * <pre>
     * {
     *   "typeAppareil": "mobile_app" | "hardware_sensor",
     *   "transmissionIntervalSeconds": 30,
     *   "cleActivation": "GF-XXXX-XXXX-XXXX"   // hardware only, stored as device name for now
     * }
     * </pre>
     */
    @PatchMapping
    public Mono<ResponseEntity<AppareilV1>> updateDeviceSettings(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestBody Map<String, Object> body
    ) {
        return Mono.fromCallable(() -> {
            UUID platform_id = resolvePlatformId(exchange);
            requireObject(platform_id, objetId);

            Device device = manage_device_use_case.listDevices(platform_id, objetId).stream()
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appareil introuvable."));

            // Resolve requested device type (optional field)
            DeviceType requested_type = device.type();
            if (body.containsKey("typeAppareil")) {
                String raw_type = String.valueOf(body.get("typeAppareil"));
                requested_type = DeviceType.fromValue(raw_type)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "typeAppareil inconnu : '" + raw_type + "'. Valeurs acceptées : mobile_app, hardware_sensor."
                        ));
            }

            // Resolve requested interval (optional field)
            int requested_interval = device.transmission_interval_seconds();
            if (body.containsKey("transmissionIntervalSeconds")) {
                try {
                    requested_interval = Integer.parseInt(String.valueOf(body.get("transmissionIntervalSeconds")));
                } catch (NumberFormatException e) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "transmissionIntervalSeconds doit être un entier.");
                }
                if (requested_interval < Device.MIN_TRANSMISSION_INTERVAL_SECONDS
                        || requested_interval > Device.MAX_TRANSMISSION_INTERVAL_SECONDS) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "transmissionIntervalSeconds doit être entre "
                                    + Device.MIN_TRANSMISSION_INTERVAL_SECONDS + " et "
                                    + Device.MAX_TRANSMISSION_INTERVAL_SECONDS + ".");
                }
            }

            // For hardware devices, the activation key is stored as the device name
            // so it appears in the management UI and audit logs.
            String device_name = device.name();
            if (requested_type == DeviceType.HARDWARE_SENSOR && body.containsKey("cleActivation")) {
                String cle = String.valueOf(body.get("cleActivation")).trim();
                if (!cle.isEmpty()) {
                    device_name = "Boîtier — " + cle;
                }
            }

            // Apply: update name if needed, then register new device type by
            // replacing the existing device (delete + re-create preserves the
            // one-device-per-object invariant while allowing type changes).
            //
            // Simple update path: if only the interval or name changes (same type),
            // we can update in-place without breaking any QR tokens.
            if (requested_type == device.type()) {
                Device updated = manage_device_use_case.updateDevice(
                        platform_id, objetId, device.id(), device_name
                );
                // Interval change requires a new Device instance (field is final).
                // We re-create if the interval changed.
                if (requested_interval != device.transmission_interval_seconds()) {
                    manage_device_use_case.deactivateDevice(platform_id, objetId, device.id());
                    Device replacement = manage_device_use_case.registerDevice(
                            platform_id, objetId, device_name, requested_type, requested_interval
                    );
                    return ResponseEntity.ok(V1Mapper.toAppareil(replacement));
                }
                return ResponseEntity.ok(V1Mapper.toAppareil(updated));
            }

            // Type change: deactivate old device, register new one.
            manage_device_use_case.deactivateDevice(platform_id, objetId, device.id());
            Device replacement = manage_device_use_case.registerDevice(
                    platform_id, objetId, device_name, requested_type, requested_interval
            );
            return ResponseEntity.ok(V1Mapper.toAppareil(replacement));

        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    private UUID resolvePlatformId(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
    }

    private PlatformObject requireObject(UUID platform_id, UUID object_id) {
        return manage_platform_object_use_case.getObject(platform_id, object_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Objet introuvable."));
    }
}
