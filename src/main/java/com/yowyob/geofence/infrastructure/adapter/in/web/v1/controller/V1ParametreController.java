package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.model.TrendType;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.domain.port.in.ManageGeospatialParameterRulesUseCase;
import com.yowyob.geofence.domain.port.in.ManageNumericParameterRulesUseCase;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.in.ManageStringParameterRulesUseCase;
import com.yowyob.geofence.domain.port.out.AlertPersistencePort;
import com.yowyob.geofence.domain.port.out.AlertStatePersistencePort;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import com.yowyob.geofence.domain.port.out.NumericRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametreV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Parameter endpoints nested under monitored objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/objets/{objetId}/parametres")
public class V1ParametreController {

    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ManageParameterUseCase manage_parameter_use_case;
    private final V1PlatformContextService v1_platform_context_service;
    private final NumericRulePersistencePort numeric_rule_port;
    private final GeospatialRulePersistencePort geospatial_rule_port;
    private final PossibleValuePersistencePort possible_value_port;
    private final ManageNumericParameterRulesUseCase numeric_rules_use_case;
    private final ManageGeospatialParameterRulesUseCase geo_rules_use_case;
    private final ManageStringParameterRulesUseCase string_rules_use_case;
    private final ParameterMeasurementPersistencePort measurement_port;
    private final AlertPersistencePort alert_port;
    private final AlertStatePersistencePort alert_state_port;

    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), 4326);

    public V1ParametreController(
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ManageParameterUseCase manage_parameter_use_case,
            V1PlatformContextService v1_platform_context_service,
            NumericRulePersistencePort numeric_rule_port,
            GeospatialRulePersistencePort geospatial_rule_port,
            PossibleValuePersistencePort possible_value_port,
            ManageNumericParameterRulesUseCase numeric_rules_use_case,
            ManageGeospatialParameterRulesUseCase geo_rules_use_case,
            ManageStringParameterRulesUseCase string_rules_use_case,
            ParameterMeasurementPersistencePort measurement_port,
            AlertPersistencePort alert_port,
            AlertStatePersistencePort alert_state_port
    ) {
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.manage_parameter_use_case = manage_parameter_use_case;
        this.v1_platform_context_service = v1_platform_context_service;
        this.numeric_rule_port = numeric_rule_port;
        this.geospatial_rule_port = geospatial_rule_port;
        this.possible_value_port = possible_value_port;
        this.numeric_rules_use_case = numeric_rules_use_case;
        this.geo_rules_use_case = geo_rules_use_case;
        this.string_rules_use_case = string_rules_use_case;
        this.measurement_port = measurement_port;
        this.alert_port = alert_port;
        this.alert_state_port = alert_state_port;
    }

    @GetMapping
    public Mono<ResponseEntity<List<ParametreV1>>> list(
            ServerWebExchange exchange,
            @PathVariable UUID objetId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        List<ParametreV1> parametres = manage_parameter_use_case.listParameters(platform_id, objetId, null).stream()
                .map(V1Mapper::toParametre)
                .toList();
        return Mono.just(ResponseEntity.ok(parametres));
    }

    @GetMapping("/{parametreId}")
    public Mono<ResponseEntity<Object>> get(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @PathVariable UUID parametreId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        ObjectParameter parameter = manage_parameter_use_case.getParameter(platform_id, objetId, parametreId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paramètre introuvable."));

        Object dto = switch (parameter) {
            case NumericParameter numeric -> V1Mapper.toParametreNumeriqueComplet(
                    numeric,
                    numeric_rule_port.findSimpleByParameterId(parametreId),
                    numeric_rule_port.findDynamicByParameterId(parametreId),
                    numeric_rule_port.findTrendByParameterId(parametreId)
            );
            case GeospatialParameter geo -> V1Mapper.toParametreGeospatialComplet(
                    geo,
                    geospatial_rule_port.findAllCirclesByParameterId(parametreId),
                    geospatial_rule_port.findAllPolygonsByParameterId(parametreId),
                    geospatial_rule_port.findRouteByParameterId(parametreId)
            );
            case StringParameter str -> {
                List<PossibleValue> values = possible_value_port.findAllByStringParameterId(parametreId);
                yield V1Mapper.toParametreChaineComplet(str, values);
            }
            default -> V1Mapper.toParametre(parameter);
        };

        return Mono.just(ResponseEntity.ok(dto));
    }

    @PostMapping
    @SuppressWarnings("unchecked")
    public Mono<ResponseEntity<Object>> create(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestBody Map<String, Object> body
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        String nom = requireString(body, "nom");
        String type = requireString(body, "type").toUpperCase();
        String last_value = body.getOrDefault("derniereValeur", "{}").toString();

        ObjectParameter parameter = switch (type) {
            case "NUMERIQUE", "NUMERIC" -> manage_parameter_use_case.createNumericParameter(
                    platform_id, objetId, nom, last_value, BigDecimal.valueOf(0.01)
            );
            case "GEOSPATIAL" -> manage_parameter_use_case.createGeospatialParameter(
                    platform_id, objetId, nom, last_value
            );
            case "CHAINE", "STRING" -> manage_parameter_use_case.createStringParameter(
                    platform_id, objetId, nom, last_value
            );
            default -> throw new IllegalArgumentException("Type de paramètre inconnu: " + type);
        };

        // Persist configuration rules after parameter creation
        Object dto;
        if (parameter instanceof NumericParameter numeric) {
            persistNumericRules(platform_id, objetId, numeric.id(), body);
            dto = V1Mapper.toParametreNumeriqueComplet(
                    numeric,
                    numeric_rule_port.findSimpleByParameterId(numeric.id()),
                    numeric_rule_port.findDynamicByParameterId(numeric.id()),
                    numeric_rule_port.findTrendByParameterId(numeric.id())
            );
        } else if (parameter instanceof GeospatialParameter geo) {
            persistGeospatialRules(platform_id, objetId, geo.id(), body);
            dto = V1Mapper.toParametreGeospatialComplet(
                    geo,
                    geospatial_rule_port.findAllCirclesByParameterId(geo.id()),
                    geospatial_rule_port.findAllPolygonsByParameterId(geo.id()),
                    geospatial_rule_port.findRouteByParameterId(geo.id())
            );
        } else if (parameter instanceof StringParameter str) {
            persistStringRules(platform_id, objetId, str.id(), body);
            List<PossibleValue> values = possible_value_port.findAllByStringParameterId(str.id());
            dto = V1Mapper.toParametreChaineComplet(str, values);
        } else {
            dto = V1Mapper.toParametre(parameter);
        }

        return Mono.just(ResponseEntity.status(HttpStatus.CREATED).body(dto));
    }

    @PutMapping("/{parametreId}")
    @SuppressWarnings("unchecked")
    public Mono<ResponseEntity<Object>> update(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @PathVariable UUID parametreId,
            @RequestBody Map<String, Object> body
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);

        ObjectParameter parameter;
        if (body.containsKey("nom")) {
            parameter = manage_parameter_use_case.updateParameterName(
                    platform_id, objetId, parametreId, requireString(body, "nom")
            );
        } else if (body.containsKey("derniereValeur")) {
            parameter = manage_parameter_use_case.updateParameterValue(
                    platform_id, objetId, parametreId, body.get("derniereValeur").toString()
            );
        } else {
            // Configuration-only update: fetch existing parameter
            parameter = manage_parameter_use_case.getParameter(platform_id, objetId, parametreId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paramètre introuvable."));
        }

        // Persist configuration rules
        Object dto;
        if (parameter instanceof NumericParameter numeric) {
            if (body.containsKey("regles")) {
                persistNumericRules(platform_id, objetId, parametreId, body);
            }
            dto = V1Mapper.toParametreNumeriqueComplet(
                    numeric,
                    numeric_rule_port.findSimpleByParameterId(parametreId),
                    numeric_rule_port.findDynamicByParameterId(parametreId),
                    numeric_rule_port.findTrendByParameterId(parametreId)
            );
        } else if (parameter instanceof GeospatialParameter geo) {
            if (body.containsKey("configuration")) {
                persistGeospatialRules(platform_id, objetId, parametreId, body);
            }
            dto = V1Mapper.toParametreGeospatialComplet(
                    geo,
                    geospatial_rule_port.findAllCirclesByParameterId(parametreId),
                    geospatial_rule_port.findAllPolygonsByParameterId(parametreId),
                    geospatial_rule_port.findRouteByParameterId(parametreId)
            );
        } else if (parameter instanceof StringParameter str) {
            if (body.containsKey("configuration")) {
                persistStringRules(platform_id, objetId, parametreId, body);
            }
            List<PossibleValue> values = possible_value_port.findAllByStringParameterId(parametreId);
            dto = V1Mapper.toParametreChaineComplet(str, values);
        } else {
            dto = V1Mapper.toParametre(parameter);
        }

        return Mono.just(ResponseEntity.ok(dto));
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{parametreId}")
    public Mono<ResponseEntity<Void>> delete(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @PathVariable UUID parametreId
    ) {
        UUID platform_id = resolvePlatformId(exchange);

        manage_parameter_use_case.getParameter(platform_id, objetId, parametreId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paramètre introuvable."));

        // 1. Delete alert states (debounce state) tied to this parameter
        alert_state_port.deleteAllByParameterId(parametreId);

        // 2. Delete alerts triggered by this parameter
        alert_port.deleteAllByParameterId(parametreId);

        // 3. Delete all measurements for this parameter
        measurement_port.deleteAllByParameterId(parametreId);

        // 4. Delete type-specific rules
        manage_parameter_use_case.getParameter(platform_id, objetId, parametreId)
                .ifPresent(parameter -> {
                    if (parameter instanceof NumericParameter) {
                        numeric_rules_use_case.clearRules(platform_id, objetId, parametreId);
                    } else if (parameter instanceof GeospatialParameter) {
                        geospatial_rule_port.deleteCircleByParameterId(parametreId);
                        geospatial_rule_port.deletePolygonByParameterId(parametreId);
                        geospatial_rule_port.deleteRouteByParameterId(parametreId);
                    } else if (parameter instanceof StringParameter) {
                        possible_value_port.deleteAllByStringParameterId(parametreId);
                    }
                });

        // 5. Delete the parameter itself
        manage_parameter_use_case.deleteParameter(platform_id, objetId, parametreId);
        return Mono.just(ResponseEntity.noContent().<Void>build());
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

    private static String requireString(Map<String, Object> body, String field) {
        Object value = body.get(field);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException(field + " est requis.");
        }
        return value.toString().trim();
    }

    // -------------------------------------------------------------------------
    // Rule persistence helpers
    // -------------------------------------------------------------------------

    /**
     * Persists numeric alert rules from the V1 payload.
     *
     * <p>The payload contains a "regles" array where each rule has a "type" discriminator.
     * Rule kinds are independent (separate tables): SEUIL_SIMPLE, SEUIL_DYNAMIQUE and TENDANCE
     * may be combined on the same parameter, so every kind present in the payload is persisted.</p>
     */
    @SuppressWarnings("unchecked")
    private void persistNumericRules(UUID platformId, UUID objectId, UUID parameterId, Map<String, Object> body) {
        List<Map<String, Object>> regles = (List<Map<String, Object>>) body.get("regles");
        if (regles == null || regles.isEmpty()) {
            numeric_rules_use_case.clearRules(platformId, objectId, parameterId);
            return;
        }

        BigDecimal minVal = null;
        BigDecimal maxVal = null;
        boolean alertBelow = false;
        boolean alertAbove = false;
        List<ManageNumericParameterRulesUseCase.TimeSlotInput> dynamicSlots = null;
        TrendType trendType = null;
        BigDecimal trendDelta = null;
        Integer trendDurationMinutes = null;

        for (Map<String, Object> regle : regles) {
            String type = regle.getOrDefault("type", "").toString();

            if ("SEUIL_SIMPLE".equals(type)) {
                String direction = regle.getOrDefault("direction", "").toString();
                Object valeurObj = regle.get("valeur");
                if (valeurObj != null) {
                    BigDecimal valeur = new BigDecimal(valeurObj.toString());
                    if ("min".equals(direction)) {
                        minVal = valeur;
                        alertBelow = true;
                    } else if ("max".equals(direction)) {
                        maxVal = valeur;
                        alertAbove = true;
                    }
                }
            } else if ("SEUIL_DYNAMIQUE".equals(type)) {
                List<Map<String, Object>> plages = (List<Map<String, Object>>) regle.get("plagesHoraires");
                if (plages != null && !plages.isEmpty()) {
                    List<ManageNumericParameterRulesUseCase.TimeSlotInput> slots = new ArrayList<>();
                    for (Map<String, Object> plage : plages) {
                        LocalTime start = LocalTime.parse(plage.get("heureDebut").toString());
                        LocalTime end   = LocalTime.parse(plage.get("heureFin").toString());
                        BigDecimal slotMin = plage.get("valeurMin") != null ? new BigDecimal(plage.get("valeurMin").toString()) : null;
                        BigDecimal slotMax = plage.get("valeurMax") != null ? new BigDecimal(plage.get("valeurMax").toString()) : null;
                        slots.add(new ManageNumericParameterRulesUseCase.TimeSlotInput(
                                start, end, slotMin, slotMax, slotMin != null, slotMax != null
                        ));
                    }
                    dynamicSlots = slots;
                }
            } else if ("TENDANCE".equals(type)) {
                String dir = regle.getOrDefault("direction", "variation").toString().toUpperCase();
                trendDelta = new BigDecimal(regle.getOrDefault("deltaValeur", "10").toString());
                int fenetreSecondes = Integer.parseInt(regle.getOrDefault("fenetreSecondes", "300").toString());
                trendDurationMinutes = Math.max(1, fenetreSecondes / 60);
                trendType = switch (dir) {
                    case "HAUSSE" -> TrendType.HAUSSE;
                    case "BAISSE" -> TrendType.BAISSE;
                    default -> TrendType.VARIATION;
                };
            }
        }

        // Persist each kind independently so combined configurations survive.
        if (alertBelow || alertAbove) {
            numeric_rules_use_case.setSimpleThreshold(
                    platformId, objectId, parameterId,
                    minVal, maxVal, alertBelow, alertAbove
            );
        } else {
            numeric_rules_use_case.clearSimpleThreshold(platformId, objectId, parameterId);
        }

        if (dynamicSlots != null) {
            numeric_rules_use_case.setDynamicThreshold(platformId, objectId, parameterId, dynamicSlots);
        }

        if (trendType != null && trendDelta != null && trendDurationMinutes != null) {
            numeric_rules_use_case.setTrend(
                    platformId, objectId, parameterId, trendType, trendDelta, trendDurationMinutes
            );
        }
    }

    /**
     * Persists geospatial zone/route rules from the V1 payload.
     * The payload contains a "configuration" object with zonesCercle, zonesPolygone, trajetPredefini.
     *
     * <p>The V1 contract carries lists of zones, so every received zone is stored (P4) instead of
     * keeping only the first one. Zones are replaced as a whole for the kind being sent: sending
     * {@code zonesCercle} drops the previous circles before storing the new ones; omitting the key
     * leaves existing zones untouched.</p>
     */
    @SuppressWarnings("unchecked")
    private void persistGeospatialRules(UUID platformId, UUID objectId, UUID parameterId, Map<String, Object> body) {
        Map<String, Object> config = (Map<String, Object>) body.get("configuration");
        if (config == null) return;

        // Circle zones — all of them, each one keeping its own name.
        List<Map<String, Object>> zonesCercle = (List<Map<String, Object>>) config.get("zonesCercle");
        if (zonesCercle != null) {
            geo_rules_use_case.deleteCircleZone(platformId, objectId, parameterId);
            for (Map<String, Object> zone : zonesCercle) {
                Map<String, Object> centre = (Map<String, Object>) zone.get("centre");
                if (centre == null) continue;
                List<Number> coords = (List<Number>) centre.get("coordinates");
                if (coords == null || coords.size() < 2) continue;
                double lng = coords.get(0).doubleValue();
                double lat = coords.get(1).doubleValue();
                Point centerPoint = GEOMETRY_FACTORY.createPoint(new Coordinate(lng, lat));
                int radius = Integer.parseInt(zone.getOrDefault("rayonMetres", "5000").toString());
                ZoneRuleType ruleType = extractZoneRuleType(zone);
                geo_rules_use_case.addCircleZone(
                        platformId, objectId, parameterId, centerPoint, radius, ruleType, zoneName(zone)
                );
            }
        }

        // Polygon zones — all of them, each one keeping its own name.
        List<Map<String, Object>> zonesPolygone = (List<Map<String, Object>>) config.get("zonesPolygone");
        if (zonesPolygone != null) {
            geo_rules_use_case.deletePolygonZone(platformId, objectId, parameterId);
            for (Map<String, Object> zone : zonesPolygone) {
                Map<String, Object> polygone = (Map<String, Object>) zone.get("polygone");
                if (polygone == null) continue;
                List<List<List<Number>>> rings = (List<List<List<Number>>>) polygone.get("coordinates");
                if (rings == null || rings.isEmpty()) continue;
                List<List<Number>> ring = rings.get(0);
                Coordinate[] jtsCoords = ring.stream()
                        .map(pt -> new Coordinate(pt.get(0).doubleValue(), pt.get(1).doubleValue()))
                        .toArray(Coordinate[]::new);
                // Close ring if needed
                if (jtsCoords.length > 0 &&
                        (jtsCoords[0].x != jtsCoords[jtsCoords.length - 1].x ||
                         jtsCoords[0].y != jtsCoords[jtsCoords.length - 1].y)) {
                    Coordinate[] closed = new Coordinate[jtsCoords.length + 1];
                    System.arraycopy(jtsCoords, 0, closed, 0, jtsCoords.length);
                    closed[jtsCoords.length] = jtsCoords[0];
                    jtsCoords = closed;
                }
                Polygon polygon = GEOMETRY_FACTORY.createPolygon(jtsCoords);
                ZoneRuleType ruleType = extractZoneRuleType(zone);
                geo_rules_use_case.addPolygonZone(
                        platformId, objectId, parameterId, polygon, ruleType, zoneName(zone)
                );
            }
        }

        // Predefined route
        Map<String, Object> trajet = (Map<String, Object>) config.get("trajetPredefini");
        if (trajet != null) {
            String routeName = trajet.getOrDefault("nom", "Trajet principal").toString();
            int tolerance = Integer.parseInt(trajet.getOrDefault("toleranceMetres", "100").toString());
            Map<String, Object> ligne = (Map<String, Object>) trajet.get("ligne");
            if (ligne != null) {
                List<List<Number>> coords = (List<List<Number>>) ligne.get("coordinates");
                if (coords != null && coords.size() >= 2) {
                    Coordinate[] jtsCoords = coords.stream()
                            .map(pt -> new Coordinate(pt.get(0).doubleValue(), pt.get(1).doubleValue()))
                            .toArray(Coordinate[]::new);
                    LineString path = GEOMETRY_FACTORY.createLineString(jtsCoords);
                    geo_rules_use_case.setRoute(platformId, objectId, parameterId, routeName, path, tolerance, true);
                }
            }
        } else {
            geo_rules_use_case.deleteRoute(platformId, objectId, parameterId);
        }
    }

    /**
     * Persists string allowed/triggering values from the V1 payload.
     * The payload contains a "configuration" object with valeursAutorisees and valeursDeclenchantes.
     */
    @SuppressWarnings("unchecked")
    private void persistStringRules(UUID platformId, UUID objectId, UUID parameterId, Map<String, Object> body) {
        Map<String, Object> config = (Map<String, Object>) body.get("configuration");
        if (config == null) return;

        List<String> autorisees = (List<String>) config.getOrDefault("valeursAutorisees", List.of());
        List<String> declenchantes = (List<String>) config.getOrDefault("valeursDeclenchantes", List.of());

        List<ManageStringParameterRulesUseCase.PossibleValueInput> inputs = autorisees.stream()
                .map(v -> new ManageStringParameterRulesUseCase.PossibleValueInput(v, declenchantes.contains(v)))
                .toList();

        string_rules_use_case.replacePossibleValues(platformId, objectId, parameterId, inputs);
    }

    /**
     * Reads the optional zone name from the payload ("nom"), returning {@code null} when absent
     * so the persistence layer stores no name and the mapper falls back to a generic label.
     */
    private static String zoneName(Map<String, Object> zone) {
        Object nom = zone.get("nom");
        if (nom == null) return null;
        String value = nom.toString().trim();
        return value.isEmpty() ? null : value;
    }

    /**
     * Extracts ZoneRuleType from a zone map by reading the regles array.
     * Frontend sends: SORTIE → INTERDITE_SORTIE, ENTREE → INTERDITE_ENTREE
     */
    @SuppressWarnings("unchecked")
    private static ZoneRuleType extractZoneRuleType(Map<String, Object> zone) {
        List<Map<String, Object>> regles = (List<Map<String, Object>>) zone.get("regles");
        if (regles != null && !regles.isEmpty()) {
            String type = regles.get(0).getOrDefault("type", "SORTIE").toString();
            return "ENTREE".equals(type) ? ZoneRuleType.INTERDITE_ENTREE : ZoneRuleType.INTERDITE_SORTIE;
        }
        return ZoneRuleType.INTERDITE_SORTIE;
    }
}
