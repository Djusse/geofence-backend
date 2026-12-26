package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.domain.port.out.ParameterDetailsPersistencePort;
import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.application.service.devicemanager.DeviceActivationService;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ObjetSurveilleV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PhotoObjetV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponsePaginee;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Monitored objects endpoints for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/objets")
public class V1ObjetController {

    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ManageDeviceUseCase manage_device_use_case;
    private final ManageParameterUseCase manage_parameter_use_case;
    private final ManageObjectImagesUseCase manage_object_images_use_case;
    private final V1PlatformContextService v1_platform_context_service;
    private final PlatformPersistencePort platform_persistence_port;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;
    private final DeviceActivationService device_activation_service;
    private final ParameterDetailsPersistencePort parameter_details_port;

    public V1ObjetController(
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ManageDeviceUseCase manage_device_use_case,
            ManageParameterUseCase manage_parameter_use_case,
            ManageObjectImagesUseCase manage_object_images_use_case,
            V1PlatformContextService v1_platform_context_service,
            PlatformPersistencePort platform_persistence_port,
            ParameterMeasurementPersistencePort measurement_persistence_port,
            DeviceActivationService device_activation_service,
            ParameterDetailsPersistencePort parameter_details_port
    ) {
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.manage_device_use_case = manage_device_use_case;
        this.manage_parameter_use_case = manage_parameter_use_case;
        this.manage_object_images_use_case = manage_object_images_use_case;
        this.v1_platform_context_service = v1_platform_context_service;
        this.platform_persistence_port = platform_persistence_port;
        this.measurement_persistence_port = measurement_persistence_port;
        this.device_activation_service = device_activation_service;
        this.parameter_details_port = parameter_details_port;
    }

    @GetMapping
    public Mono<ResponseEntity<ReponsePaginee<ObjetSurveilleV1>>> list(
            ServerWebExchange exchange,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limite,
            @RequestParam(required = false) String recherche,
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String identifiantUtilisateur,
            @RequestParam(required = false) String triPar,
            @RequestParam(defaultValue = "desc") String ordreTri
    ) {
        return Mono.fromCallable(() -> {
            UUID platform_id = resolvePlatformId(exchange);
            UUID owner_user_id = resolveOwnerUserId(platform_id);
            Map<UUID, Instant> latest = measurement_persistence_port.findLatestDateByObject(platform_id);
            List<ObjetSurveilleV1> objects = manage_platform_object_use_case.listObjects(platform_id).stream()
                    .filter(obj -> matchesRecherche(obj, recherche))
                    .filter(obj -> matchesStatut(obj, statut))
                    .filter(obj -> matchesIdentifiantUtilisateur(obj, identifiantUtilisateur))
                    .sorted(buildComparator(triPar, ordreTri))
                    .map(obj -> toObjetSummary(obj, owner_user_id, latest.get(obj.id())))
                    .toList();
            return ResponseEntity.ok(ReponsePaginee.of(objects, page, limite));
        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    @GetMapping("/{objetId}")
    public Mono<ResponseEntity<ObjetSurveilleV1>> get(
            ServerWebExchange exchange,
            @PathVariable UUID objetId
    ) {
        return Mono.fromCallable(() -> {
            UUID platform_id = resolvePlatformId(exchange);
            UUID owner_user_id = resolveOwnerUserId(platform_id);
            PlatformObject object = manage_platform_object_use_case.getObject(platform_id, objetId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Objet introuvable."));
            return ResponseEntity.ok(toObjetDetail(object, owner_user_id));
        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    @PostMapping
    public Mono<ResponseEntity<ObjetSurveilleV1>> create(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        return Mono.fromCallable(() -> {
            UUID platform_id = resolvePlatformId(exchange);
            UUID owner_user_id = resolveOwnerUserId(platform_id);
            String nom = requireStringField(body, "nom");
            String description = body.get("description") != null ? String.valueOf(body.get("description")) : null;
            String type = body.containsKey("type") ? String.valueOf(body.get("type")) : "General";
            String external_user_id = body.get("identifiantUtilisateur") != null
                    ? String.valueOf(body.get("identifiantUtilisateur"))
                    : null;

            // Device type — defaults to mobile_app when absent (backward compat).
            DeviceType device_type = DeviceType.MOBILE_APP;
            if (body.containsKey("typeAppareil")) {
                String raw = String.valueOf(body.get("typeAppareil"));
                device_type = DeviceType.fromValue(raw).orElseThrow(() ->
                        new IllegalArgumentException("typeAppareil inconnu : '" + raw + "'."));
            }

            // Transmission interval — defaults to Device.DEFAULT when absent (L6).
            Integer transmission_interval = null;
            if (body.containsKey("transmissionIntervalSeconds")) {
                try {
                    transmission_interval = Integer.parseInt(
                            String.valueOf(body.get("transmissionIntervalSeconds")));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("transmissionIntervalSeconds doit être un entier.");
                }
            }

            // Activation code of a sensor in stock: refused before anything is created.
            String activation_code = null;
            if (device_type == DeviceType.HARDWARE_SENSOR && body.get("cleActivation") != null
                    && !String.valueOf(body.get("cleActivation")).isBlank()) {
                activation_code = String.valueOf(body.get("cleActivation"));
                device_activation_service.check(activation_code, null);
            }

            PlatformObject object = manage_platform_object_use_case.registerObject(
                    platform_id, nom, UUID.randomUUID(), description, type, external_user_id
            );
            Device device = manage_device_use_case.registerDevice(
                    platform_id, object.id(), "Dispositif — " + nom, device_type, transmission_interval
            );
            if (activation_code != null) {
                try {
                    device = device_activation_service.activate(platform_id, object.id(), activation_code).device();
                } catch (RuntimeException e) {
                    manage_platform_object_use_case.deleteObject(platform_id, object.id());
                    throw e;
                }
                return ResponseEntity.status(HttpStatus.CREATED).body(toObjetDetail(object, owner_user_id));
            }
            ObjetSurveilleV1 response = V1Mapper.toObjet(
                    object, owner_user_id, null, null, null,
                    List.of(), List.of(device), List.of(), true, Map.of()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    @PutMapping("/{objetId}")
    public Mono<ResponseEntity<ObjetSurveilleV1>> update(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestBody Map<String, String> body
    ) {
        return Mono.fromCallable(() -> {
            UUID platform_id = resolvePlatformId(exchange);
            UUID owner_user_id = resolveOwnerUserId(platform_id);
            String nom = body.get("nom");
            if (nom == null || nom.isBlank()) {
                throw new IllegalArgumentException("Le nom est requis pour la mise à jour.");
            }
            PlatformObject object = manage_platform_object_use_case.updateObject(
                    platform_id,
                    objetId,
                    nom,
                    body.get("description"),
                    body.get("type")
            );
            return ResponseEntity.ok(toObjetDetail(object, owner_user_id));
        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    @DeleteMapping("/{objetId}")
    public Mono<ResponseEntity<Void>> delete(
            ServerWebExchange exchange,
            @PathVariable UUID objetId
    ) {
        return Mono.fromCallable(() -> {
            UUID platform_id = resolvePlatformId(exchange);
            manage_platform_object_use_case.deleteObject(platform_id, objetId);
            return ResponseEntity.noContent().<Void>build();
        }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
    }

    private UUID resolvePlatformId(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
    }

    private UUID resolveOwnerUserId(UUID platform_id) {
        Platform platform = platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plateforme introuvable."));
        return platform.developer_id();
    }

    private ObjetSurveilleV1 toObjetSummary(PlatformObject object, UUID owner_user_id, Instant derniere_mesure_at) {
        List<PhotoObjetV1> photos = manage_object_images_use_case.listImages(object.platform_id(), object.id()).stream()
                .map(PhotoObjetV1::fromDomain)
                .toList();
        return V1Mapper.toObjet(object, owner_user_id, null, null, derniere_mesure_at, List.of(), List.of(), photos, false, Map.of());
    }

    private ObjetSurveilleV1 toObjetDetail(PlatformObject object, UUID owner_user_id) {
        List<ObjectParameter> parametres = manage_parameter_use_case.listParameters(
                object.platform_id(), object.id(), null
        );
        List<Device> appareils = manage_device_use_case.listDevices(object.platform_id(), object.id());
        Instant derniere_mesure_at = parametres.stream()
                .map(p -> measurement_persistence_port.findLatestByParameterId(p.id()).orElse(null))
                .filter(m -> m != null)
                .map(m -> m.recordedAt())
                .max(Instant::compareTo)
                .orElse(null);
        List<PhotoObjetV1> photos = manage_object_images_use_case.listImages(object.platform_id(), object.id()).stream()
                .map(PhotoObjetV1::fromDomain)
                .toList();
        return V1Mapper.toObjet(
                object,
                owner_user_id,
                null,
                null,
                derniere_mesure_at,
                parametres,
                appareils,
                photos,
                true,
                parameter_details_port.findAll(parametres.stream().map(ObjectParameter::id).toList())
        );
    }

    private static boolean matchesRecherche(PlatformObject object, String recherche) {
        if (recherche == null || recherche.isBlank()) {
            return true;
        }
        return object.name().toLowerCase(Locale.ROOT).contains(recherche.toLowerCase(Locale.ROOT));
    }

    private static boolean matchesStatut(PlatformObject object, String statut) {
        if (statut == null || statut.isBlank()) {
            return true;
        }
        return V1Mapper.toStatutObjet(object.isActive()).equalsIgnoreCase(statut);
    }

    /**
     * P5 : filtre exact sur l'identifiant utilisateur externe fourni par le partenaire.
     */
    private static boolean matchesIdentifiantUtilisateur(PlatformObject object, String identifiantUtilisateur) {
        if (identifiantUtilisateur == null || identifiantUtilisateur.isBlank()) {
            return true;
        }
        String stored = object.external_user_id();
        return stored != null && stored.equalsIgnoreCase(identifiantUtilisateur.trim());
    }

    private static Comparator<PlatformObject> buildComparator(String triPar, String ordreTri) {
        Comparator<PlatformObject> comparator = switch (triPar == null ? "createdAt" : triPar) {
            case "nom" -> Comparator.comparing(PlatformObject::name, String.CASE_INSENSITIVE_ORDER);
            case "updatedAt" -> Comparator.comparing(PlatformObject::updated_at);
            default -> Comparator.comparing(PlatformObject::created_at);
        };
        return "asc".equalsIgnoreCase(ordreTri) ? comparator : comparator.reversed();
    }

    private static String requireField(Map<String, String> body, String field) {
        String value = body.get(field);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " est requis.");
        }
        return value.trim();
    }

    private static String requireStringField(Map<String, Object> body, String field) {
        Object value = body.get(field);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(field + " est requis.");
        }
        return String.valueOf(value).trim();
    }
}
