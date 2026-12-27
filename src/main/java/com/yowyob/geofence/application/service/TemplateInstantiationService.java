package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ParameterDetails;
import com.yowyob.geofence.domain.port.out.ParameterDetailsPersistencePort;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.NumericRuleConfiguration;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ObjectTemplate;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.model.TrendType;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.config.IngestionProperties;
import com.yowyob.geofence.domain.port.in.InstantiateTemplateUseCase;
import com.yowyob.geofence.domain.port.in.InstantiationResult;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import com.yowyob.geofence.domain.port.in.ManageGeospatialParameterRulesUseCase;
import com.yowyob.geofence.domain.port.in.ManageNumericParameterRulesUseCase;
import com.yowyob.geofence.domain.port.in.ManageObjectTemplateUseCase;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.in.ManageStringParameterRulesUseCase;
import com.yowyob.geofence.domain.port.in.ParameterInstantiationInput;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TemplateInstantiationService implements InstantiateTemplateUseCase {

    private final ManageObjectTemplateUseCase manage_object_template_use_case;
    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ManageDeviceUseCase manage_device_use_case;
    private final ManageParameterUseCase manage_parameter_use_case;
    private final ManageNumericParameterRulesUseCase numeric_rules_use_case;
    private final ManageGeospatialParameterRulesUseCase geo_rules_use_case;
    private final ManageStringParameterRulesUseCase string_rules_use_case;
    private final ParameterDetailsPersistencePort parameter_details_port;
    private final IngestionProperties ingestionProperties;

    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), 4326);

    public TemplateInstantiationService(
            ManageObjectTemplateUseCase manage_object_template_use_case,
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ManageDeviceUseCase manage_device_use_case,
            ManageParameterUseCase manage_parameter_use_case,
            ManageNumericParameterRulesUseCase numeric_rules_use_case,
            ManageGeospatialParameterRulesUseCase geo_rules_use_case,
            ManageStringParameterRulesUseCase string_rules_use_case,
            ParameterDetailsPersistencePort parameter_details_port,
            IngestionProperties ingestionProperties
    ) {
        this.manage_object_template_use_case = manage_object_template_use_case;
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.manage_device_use_case = manage_device_use_case;
        this.manage_parameter_use_case = manage_parameter_use_case;
        this.numeric_rules_use_case = numeric_rules_use_case;
        this.geo_rules_use_case = geo_rules_use_case;
        this.string_rules_use_case = string_rules_use_case;
        this.parameter_details_port = parameter_details_port;
        this.ingestionProperties = ingestionProperties;
    }

    /**
     * Instantiates an object from a template.
     *
     * <p>The whole operation runs inside a single transaction (P1 bis): if a parameter cannot be
     * created (for example {@code PARAMETER_LIMIT_EXCEEDED}), the object and device created
     * earlier in the method are rolled back instead of leaving a phantom object that pollutes the
     * usage counters.</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public InstantiationResult instantiate(
            UUID platformId,
            UUID templateId,
            String objectName,
            String externalUserId,
            List<ParameterInstantiationInput> parameters
    ) {
        ObjectTemplate template = manage_object_template_use_case.get(platformId, templateId);

        // P1 fix: les paramètres du template (nom, type, règles, configuration) sont toujours
        // résolus, puis les paramètres explicites de l'appelant prennent le dessus à nom égal.
        parameters = mergeParameters(resolveParametersFromTemplate(template), parameters);

        // 1. Create the Object
        UUID externalIdentifier = UUID.randomUUID();
        PlatformObject object = manage_platform_object_use_case.registerObject(
                platformId,
                objectName,
                externalIdentifier,
                "Instantiated from template " + template.name(),
                template.id().toString(),
                externalUserId
        );

        // 2. Create the Device. A template instance is consumed by the mobile app,
        //    so the pairing medium is a QR code (device kind `mobile_app`).
        //    The interval is not part of the template payload: the documented
        //    default applies and is then carried by the QR below (L6).
        Device device = manage_device_use_case.registerDevice(
                platformId, object.id(), "Device for " + objectName, DeviceType.MOBILE_APP, null
        );

        // 3. Create Parameters and Apply Rules
        List<MobileQrConfigBuilder.ParameterSource> mobileSources = new ArrayList<>();
        for (ParameterInstantiationInput paramInput : parameters) {
            String type = paramInput.parameterType() != null ? paramInput.parameterType().toUpperCase() : "STRING";
            ObjectParameter parameter = switch (type) {
                case "NUMERIQUE", "NUMERIC" -> manage_parameter_use_case.createNumericParameter(
                        platformId, object.id(), paramInput.parameterName(), "{}", BigDecimal.valueOf(0.01)
                );
                case "GEOSPATIAL" -> manage_parameter_use_case.createGeospatialParameter(
                        platformId, object.id(), paramInput.parameterName(), "{}"
                );
                case "CHAINE", "STRING" -> manage_parameter_use_case.createStringParameter(
                        platformId, object.id(), paramInput.parameterName(), "{}"
                );
                default -> throw new IllegalArgumentException("Type de paramètre inconnu: " + type);
            };

            TemplateParameterHintResolver.Hint hint = TemplateParameterHintResolver.findHint(
                    template.parameter_types_json(),
                    paramInput.parameterName()
            );
            if (hint.unite() != null || hint.capteurMobileId() != null) {
                parameter_details_port.save(parameter.id(), new ParameterDetails(hint.unite(), hint.capteurMobileId()));
            }
            // Apply Rules
            AlertLimits limites = AlertLimits.NONE;
            if (parameter instanceof NumericParameter) {
                persistNumericRules(platformId, object.id(), parameter.id(), paramInput.rulesConfig());
                NumericRuleConfiguration rules = numeric_rules_use_case.getRules(platformId, object.id(), parameter.id());
                limites = AlertLimits.of(rules.simpleThreshold(), rules.dynamicThreshold());
            } else if (parameter instanceof GeospatialParameter) {
                persistGeospatialRules(platformId, object.id(), parameter.id(), paramInput.rulesConfig());
            } else if (parameter instanceof StringParameter) {
                persistStringRules(platformId, object.id(), parameter.id(), paramInput.rulesConfig());
            }

            mobileSources.add(new MobileQrConfigBuilder.ParameterSource(
                    parameter.id(),
                    parameter.name(),
                    parameter.parameter_type(),
                    hint.capteurMobileId(),
                    resolveValeursPossibles(paramInput, hint),
                    hint.unite(),
                    limites
            ));
        }

        // Return Result
        String ingestionUrl = ingestionProperties.buildDeviceIngestionUrl(object.id(), device.api_key());
        Map<String, Object> configurationMobile = MobileQrConfigBuilder.build(
                object.id(),
                objectName,
                ingestionUrl,
                mobileSources,
                device.type().wireValue(),
                device.transmission_interval_seconds()
        );
        return new InstantiationResult(object.id(), device.api_key(), ingestionUrl, configurationMobile);
    }

    @SuppressWarnings("unchecked")
    private static List<String> resolveValeursPossibles(
            ParameterInstantiationInput paramInput,
            TemplateParameterHintResolver.Hint hint
    ) {
        if (paramInput.rulesConfig() != null && paramInput.rulesConfig().containsKey("configuration")) {
            Object configuration = paramInput.rulesConfig().get("configuration");
            if (configuration instanceof Map<?, ?> conf) {
                Object values = conf.get("valeursAutorisees");
                if (values instanceof List<?> list && !list.isEmpty()) {
                    return list.stream()
                            .filter(String.class::isInstance)
                            .map(String.class::cast)
                            .map(String::trim)
                            .filter(value -> !value.isEmpty())
                            .toList();
                }
            }
        }
        return hint.valeursAutorisees();
    }

    @SuppressWarnings("unchecked")
    private void persistNumericRules(UUID platformId, UUID objectId, UUID parameterId, Map<String, Object> config) {
        if (config == null || !config.containsKey("regles")) return;
        List<Map<String, Object>> regles = (List<Map<String, Object>>) config.get("regles");
        if (regles == null || regles.isEmpty()) return;

        // P3 fix: traiter chaque règle indépendamment au lieu de retourner
        // dès la première règle non-SEUIL_SIMPLE. Plusieurs règles peuvent
        // coexister sur un même paramètre (ex: SEUIL_SIMPLE + TENDANCE).
        BigDecimal minVal = null;
        BigDecimal maxVal = null;
        boolean alertBelow = false;
        boolean alertAbove = false;
        boolean hasSeuilSimple = false;

        for (Map<String, Object> regle : regles) {
            String type = regle.getOrDefault("type", "").toString();
            switch (type) {
                case "SEUIL_SIMPLE" -> {
                    hasSeuilSimple = true;
                    String direction = regle.getOrDefault("direction", "").toString();
                    Object valeurObj = regle.get("valeur");
                    if (valeurObj != null) {
                        BigDecimal valeur = new BigDecimal(valeurObj.toString());
                        if ("min".equals(direction)) { minVal = valeur; alertBelow = true; }
                        else if ("max".equals(direction)) { maxVal = valeur; alertAbove = true; }
                    }
                }
                case "SEUIL_DYNAMIQUE" -> {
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
                        numeric_rules_use_case.setDynamicThreshold(platformId, objectId, parameterId, slots);
                    }
                }
                case "TENDANCE" -> {
                    String dir = regle.getOrDefault("direction", "variation").toString().toUpperCase();
                    BigDecimal delta = new BigDecimal(regle.getOrDefault("deltaValeur", "10").toString());
                    int fenetreSecondes = Integer.parseInt(regle.getOrDefault("fenetreSecondes", "300").toString());
                    int dureeMinutes = Math.max(1, fenetreSecondes / 60);
                    TrendType trendType = switch (dir) {
                        case "HAUSSE" -> TrendType.HAUSSE;
                        case "BAISSE" -> TrendType.BAISSE;
                        default -> TrendType.VARIATION;
                    };
                    numeric_rules_use_case.setTrend(platformId, objectId, parameterId, trendType, delta, dureeMinutes);
                }
                default -> { /* type inconnu, ignoré */ }
            }
        }

        // Persiste le SEUIL_SIMPLE après avoir parcouru toutes les règles
        if (hasSeuilSimple && (alertBelow || alertAbove)) {
            numeric_rules_use_case.setSimpleThreshold(
                    platformId, objectId, parameterId,
                    minVal, maxVal, alertBelow, alertAbove
            );
        }
    }

    @SuppressWarnings("unchecked")
    private void persistGeospatialRules(UUID platformId, UUID objectId, UUID parameterId, Map<String, Object> config) {
        if (config == null || !config.containsKey("configuration")) return;
        Map<String, Object> conf = (Map<String, Object>) config.get("configuration");
        if (conf == null) return;

        // P4 fix : itère sur TOUTES les zones (addCircleZone / addPolygonZone)
        // au lieu de ne prendre que le premier élément de chaque liste.
        List<Map<String, Object>> zonesCercle = (List<Map<String, Object>>) conf.get("zonesCercle");
        if (zonesCercle != null) {
            for (Map<String, Object> zone : zonesCercle) {
                try {
                    Map<String, Object> centre = (Map<String, Object>) zone.get("centre");
                    if (centre == null) continue;
                    List<Number> coords = (List<Number>) centre.get("coordinates");
                    if (coords == null || coords.size() < 2) continue;
                    Point centerPoint = GEOMETRY_FACTORY.createPoint(
                            new Coordinate(coords.get(0).doubleValue(), coords.get(1).doubleValue()));
                    int radius = Integer.parseInt(zone.getOrDefault("rayonMetres", "5000").toString());
                    ZoneRuleType ruleType = extractZoneRuleType(zone);
                    String name = zone.containsKey("nom") ? zone.get("nom").toString() : null;
                    geo_rules_use_case.addCircleZone(platformId, objectId, parameterId, centerPoint, radius, ruleType, name);
                } catch (Exception ignored) {}
            }
        }

        List<Map<String, Object>> zonesPolygone = (List<Map<String, Object>>) conf.get("zonesPolygone");
        if (zonesPolygone != null) {
            for (Map<String, Object> zone : zonesPolygone) {
                try {
                    Map<String, Object> polygone = (Map<String, Object>) zone.get("polygone");
                    if (polygone == null) continue;
                    List<List<List<Number>>> rings = (List<List<List<Number>>>) polygone.get("coordinates");
                    if (rings == null || rings.isEmpty()) continue;
                    List<List<Number>> ring = rings.get(0);
                    Coordinate[] jtsCoords = ring.stream()
                            .map(pt -> new Coordinate(pt.get(0).doubleValue(), pt.get(1).doubleValue()))
                            .toArray(Coordinate[]::new);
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
                    String name = zone.containsKey("nom") ? zone.get("nom").toString() : null;
                    geo_rules_use_case.addPolygonZone(platformId, objectId, parameterId, polygon, ruleType, name);
                } catch (Exception ignored) {}
            }
        }

        Map<String, Object> trajet = (Map<String, Object>) conf.get("trajetPredefini");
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
        }
    }

    @SuppressWarnings("unchecked")
    private void persistStringRules(UUID platformId, UUID objectId, UUID parameterId, Map<String, Object> config) {
        if (config == null || !config.containsKey("configuration")) return;
        Map<String, Object> conf = (Map<String, Object>) config.get("configuration");
        if (conf == null) return;

        List<String> autorisees = (List<String>) conf.getOrDefault("valeursAutorisees", List.of());
        List<String> declenchantes = (List<String>) conf.getOrDefault("valeursDeclenchantes", List.of());

        List<ManageStringParameterRulesUseCase.PossibleValueInput> inputs = autorisees.stream()
                .map(v -> new ManageStringParameterRulesUseCase.PossibleValueInput(v, declenchantes.contains(v)))
                .toList();

        string_rules_use_case.replacePossibleValues(platformId, objectId, parameterId, inputs);
    }

    @SuppressWarnings("unchecked")
    private static ZoneRuleType extractZoneRuleType(Map<String, Object> zone) {
        List<Map<String, Object>> regles = (List<Map<String, Object>>) zone.get("regles");
        if (regles != null && !regles.isEmpty()) {
            String type = regles.get(0).getOrDefault("type", "SORTIE").toString();
            return "ENTREE".equals(type) ? ZoneRuleType.INTERDITE_ENTREE : ZoneRuleType.INTERDITE_SORTIE;
        }
        return ZoneRuleType.INTERDITE_SORTIE;
    }

    /**
     * P1 — Résout la liste de paramètres à créer à partir du JSON du template.
     *
     * <p>Chaque entrée {@code typesParametres} porte non seulement le nom et le type, mais aussi
     * des indices de configuration ({@code valeursAutorisees}, {@code unite}, {@code capteurMobileId})
     * ainsi que, éventuellement, un bloc {@code regles} / {@code configuration}. Ces éléments sont
     * convertis en {@code rulesConfig} pour que l'instance hérite réellement des règles du template
     * (et non seulement des noms et types).</p>
     */
    @SuppressWarnings("unchecked")
    private List<ParameterInstantiationInput> resolveParametersFromTemplate(ObjectTemplate template) {
        if (template.parameter_types_json() == null || template.parameter_types_json().isBlank()) {
            return List.of();
        }
        try {
            ObjectMapper mapper = new ObjectMapper();
            List<Map<String, Object>> types = mapper.readValue(
                    template.parameter_types_json(),
                    new com.fasterxml.jackson.core.type.TypeReference<>() {}
            );
            return types.stream()
                    .filter(t -> t.get("nom") != null)
                    .map(t -> new ParameterInstantiationInput(
                            null,
                            t.get("nom").toString(),
                            t.getOrDefault("type", "STRING").toString().toUpperCase(),
                            buildRulesConfigFromTemplateEntry(t)
                    ))
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * Construit le {@code rulesConfig} attendu par les services de règles à partir d'une entrée
     * de template. Les clés plates documentées (valeursAutorisees en particulier) sont déplacées
     * sous {@code configuration}, tandis qu'un éventuel bloc {@code regles}/{@code configuration}
     * déjà présent est conservé tel quel.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> buildRulesConfigFromTemplateEntry(Map<String, Object> definition) {
        Map<String, Object> rulesConfig = new LinkedHashMap<>();

        Object explicitRules = definition.get("regles");
        if (explicitRules instanceof List<?> list && !list.isEmpty()) {
            rulesConfig.put("regles", list);
        }

        Map<String, Object> configuration = new LinkedHashMap<>();
        Object explicitConfiguration = definition.get("configuration");
        if (explicitConfiguration instanceof Map<?, ?> existing) {
            existing.forEach((key, value) -> configuration.put(String.valueOf(key), value));
        }
        Object valeursAutorisees = definition.get("valeursAutorisees");
        if (valeursAutorisees instanceof List<?> values && !values.isEmpty()) {
            configuration.putIfAbsent("valeursAutorisees", values);
        }
        Object valeursDeclenchantes = definition.get("valeursDeclenchantes");
        if (valeursDeclenchantes instanceof List<?> values && !values.isEmpty()) {
            configuration.putIfAbsent("valeursDeclenchantes", values);
        }
        Object unite = definition.get("unite");
        if (unite != null) {
            configuration.putIfAbsent("unite", unite.toString());
        }
        Object capteurMobileId = definition.get("capteurMobileId");
        if (capteurMobileId != null) {
            configuration.putIfAbsent("capteurMobileId", capteurMobileId.toString());
        }
        if (!configuration.isEmpty()) {
            rulesConfig.put("configuration", configuration);
        }
        return rulesConfig;
    }

    /**
     * Fusionne les paramètres du template et les paramètres explicites de l'appelant.
     * Un paramètre explicite remplace l'entrée de template de même nom ; s'il n'apporte pas de
     * {@code rulesConfig}, il hérite de celui du template. Les paramètres explicites absents du
     * template sont conservés.
     */
    private static List<ParameterInstantiationInput> mergeParameters(
            List<ParameterInstantiationInput> templateParameters,
            List<ParameterInstantiationInput> explicitParameters
    ) {
        List<ParameterInstantiationInput> merged = new ArrayList<>();
        List<ParameterInstantiationInput> overrides =
                explicitParameters == null ? List.of() : explicitParameters;

        for (ParameterInstantiationInput templateParameter : templateParameters) {
            String templateKey = MobileQrConfigBuilder.normalizeParametreNom(templateParameter.parameterName());
            ParameterInstantiationInput override = overrides.stream()
                    .filter(candidate -> candidate.parameterName() != null)
                    .filter(candidate -> MobileQrConfigBuilder.normalizeParametreNom(candidate.parameterName())
                            .equals(templateKey))
                    .findFirst()
                    .orElse(null);
            if (override == null) {
                merged.add(templateParameter);
                continue;
            }
            Map<String, Object> rulesConfig = override.rulesConfig();
            if (rulesConfig == null || rulesConfig.isEmpty()) {
                rulesConfig = templateParameter.rulesConfig();
            }
            merged.add(new ParameterInstantiationInput(
                    override.templateParameterId(),
                    override.parameterName(),
                    override.parameterType() != null ? override.parameterType() : templateParameter.parameterType(),
                    rulesConfig
            ));
        }

        for (ParameterInstantiationInput override : overrides) {
            boolean alreadyMerged = merged.stream()
                    .anyMatch(candidate -> candidate.parameterName() != null
                            && override.parameterName() != null
                            && MobileQrConfigBuilder.normalizeParametreNom(candidate.parameterName())
                                    .equals(MobileQrConfigBuilder.normalizeParametreNom(override.parameterName())));
            if (!alreadyMerged) {
                merged.add(override);
            }
        }
        return merged;
    }
}
