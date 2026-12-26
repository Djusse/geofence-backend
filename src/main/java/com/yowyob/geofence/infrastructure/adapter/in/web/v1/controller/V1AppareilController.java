package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.application.service.devicemanager.DeviceActivationService;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.ModelMeasure;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.DemandeActivation;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.EtatCapteur;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.GestionCapteursV1.ResultatActivation;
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
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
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
import java.time.Instant;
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
    private final com.yowyob.geofence.domain.port.out.DevicePersistencePort device_persistence_port;
    private final DeviceActivationService device_activation_service;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;

    public V1AppareilController(
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ManageDeviceUseCase manage_device_use_case,
            RegenerateDeviceApiKeyUseCase regenerate_device_api_key_use_case,
            ManageMobileConfigTokenUseCase manage_mobile_config_token_use_case,
            V1PlatformContextService v1_platform_context_service,
            com.yowyob.geofence.domain.port.out.DevicePersistencePort device_persistence_port,
            DeviceActivationService device_activation_service,
            ParameterMeasurementPersistencePort measurement_persistence_port
    ) {
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.manage_device_use_case = manage_device_use_case;
        this.regenerate_device_api_key_use_case = regenerate_device_api_key_use_case;
        this.manage_mobile_config_token_use_case = manage_mobile_config_token_use_case;
        this.v1_platform_context_service = v1_platform_context_service;
        this.device_persistence_port = device_persistence_port;
        this.device_activation_service = device_activation_service;
        this.measurement_persistence_port = measurement_persistence_port;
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
        return Mono.just(ResponseEntity.ok(toAppareil(devices.get(0))));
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
        return Mono.just(ResponseEntity.ok(toAppareil(updated)));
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
     *   "cleActivation": "YF-XXXX-XXXX-XXXX"   // hardware only, code of a sensor in stock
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
            PlatformObject object = requireObject(platform_id, objetId);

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

            if (requested_type == DeviceType.HARDWARE_SENSOR && body.get("cleActivation") != null) {
                String cle = String.valueOf(body.get("cleActivation")).trim();
                // Keys recorded before codes were verified stay accepted as long as they do not change.
                boolean unchanged = device.name().equals(DeviceActivationService.DEVICE_NAME_PREFIX + cle)
                        && device_activation_service.findLinked(objetId).isEmpty();
                if (!cle.isEmpty() && !unchanged) {
                    return ResponseEntity.ok(toAppareil(
                            device_activation_service.activate(platform_id, objetId, cle).device()));
                }
            }
            if (requested_type != DeviceType.HARDWARE_SENSOR) {
                device_activation_service.release(objetId);
            }

            // A phone must not keep the name of the sensor it replaces.
            String name = requested_type != DeviceType.HARDWARE_SENSOR
                    && device.name().startsWith(DeviceActivationService.DEVICE_NAME_PREFIX)
                    ? "Dispositif — " + object.name() : device.name();

            // Apply all changes in a single save — no delete+recreate needed.
            // withSettings() returns a new Device instance preserving the same id
            // and api_key, so the unique constraint uq_devices_one_per_object is
            // never violated.
            Device updated = device.withSettings(requested_type, requested_interval, name);
            Device saved = device_persistence_port.save(updated);
            return ResponseEntity.ok(toAppareil(saved));

        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    /** Links the sensor carrying this activation code to the object and creates its parameters. */
    @PostMapping("/activer")
    public Mono<ResponseEntity<ResultatActivation>> activate(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestBody DemandeActivation body
    ) {
        return Mono.fromCallable(() -> {
            UUID platform_id = resolvePlatformId(exchange);
            requireObject(platform_id, objetId);
            if (body.codeActivation() == null || body.codeActivation().isBlank()) {
                throw new IllegalArgumentException("Le code d'activation est requis.");
            }
            DeviceActivationService.Activation activation =
                    device_activation_service.activate(platform_id, objetId, body.codeActivation());
            return ResponseEntity.ok(new ResultatActivation(toAppareil(activation.device()),
                    activation.model().name(), activation.created(), activation.skipped()));
        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    /** State of the sensor linked to the object, without the technical details kept for the superAdmin. */
    @GetMapping("/capteur")
    public Mono<ResponseEntity<EtatCapteur>> sensorState(ServerWebExchange exchange, @PathVariable UUID objetId) {
        return Mono.fromCallable(() -> {
            requireObject(resolvePlatformId(exchange), objetId);
            return ResponseEntity.ok(device_activation_service.findLinked(objetId).map(linked -> {
                int interval = linked.connector().pollIntervalSeconds();
                boolean pull = linked.connector().mode() == DeviceConnector.Mode.PULL;
                return new EtatCapteur(true, linked.model().name(), linked.model().manufacturer(),
                        linked.device().activationCode(),
                        linked.device().status(Instant.now(), DeviceActivationService.silentAfterSeconds(interval)),
                        linked.device().lastContactAt(), linked.device().battery(), pull ? interval : null,
                        linked.model().measures().stream().map(ModelMeasure::parameterName).toList(),
                        linked.model().measures().stream()
                                .filter(measure -> !linked.device().parameterIds().containsKey(measure.key()))
                                .map(ModelMeasure::parameterName).toList());
            }).orElseGet(() -> new EtatCapteur(false, null, null, null, null, null, null, null, List.of(), List.of())));
        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    private UUID resolvePlatformId(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
    }

    private AppareilV1 toAppareil(Device device) {
        return V1Mapper.toAppareil(device, measurement_persistence_port.findLatestDate(device.object_id()).orElse(null));
    }

    private PlatformObject requireObject(UUID platform_id, UUID object_id) {
        return manage_platform_object_use_case.getObject(platform_id, object_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Objet introuvable."));
    }
}
