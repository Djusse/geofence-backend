package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ParameterType;

import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Builds {@code geofence-mobile-config} v1 payloads (mirror of web {@code mobile-qr-config.ts}).
 */
public final class MobileQrConfigBuilder {

    public static final String SCHEMA = "geofence-mobile-config";
    public static final int VERSION = 1;

    /** Device kind attached to every generated payload (décision A5). */
    public static final String DEVICE_KIND_MOBILE_APP = "mobile_app";
    public static final String DEVICE_KIND_HARDWARE_SENSOR = "hardware_sensor";
    /** Kind of the device that may consume a mobile QR config (décision A8). */
    public static final String MOBILE_QR_CONSUMER_KIND = DEVICE_KIND_MOBILE_APP;

    private static final Set<String> MOBILE_CATALOG_SENSOR_IDS = Set.of(
            "gps_position",
            "gps_vitesse",
            "gps_altitude",
            "gps_cap",
            "accelerometre",
            "batterie",
            "batterie_etat",
            "reseau_type"
    );

    private static final Map<String, String> TYPE_UNIQUE_CATALOG_BY_MOBILE_TYPE = Map.of(
            "GEOSPATIAL", "gps_position"
    );

    private MobileQrConfigBuilder() {
    }

    public record ParameterSource(
            UUID id,
            String name,
            ParameterType type,
            String capteurMobileId,
            List<String> valeursPossibles,
            String unite,
            AlertLimits limites
    ) {
        public ParameterSource {
            capteurMobileId = capteurMobileId == null || capteurMobileId.isBlank() ? null : capteurMobileId.trim();
            valeursPossibles = valeursPossibles == null ? List.of() : List.copyOf(valeursPossibles);
            unite = unite == null || unite.isBlank() ? null : unite.trim();
            limites = limites == null ? AlertLimits.NONE : limites;
        }

        public ParameterSource(
                UUID id, String name, ParameterType type, String capteurMobileId, List<String> valeursPossibles, String unite
        ) {
            this(id, name, type, capteurMobileId, valeursPossibles, unite, AlertLimits.NONE);
        }
    }

    private record AliasRule(String capteurId, String mobileType, List<String> aliases) {
    }

    private record PendingParam(ParameterSource source, String normalizedName, String mobileType) {
    }

    private static final List<AliasRule> CATALOG_ALIAS_RULES = List.of(
            new AliasRule("gps_position", "GEOSPATIAL", List.of("position", "gps", "localisation", "geo")),
            new AliasRule("gps_vitesse", "NUMERIQUE", List.of("vitesse", "speed", "velocity")),
            new AliasRule("gps_altitude", "NUMERIQUE", List.of("altitude", "alt")),
            new AliasRule("gps_cap", "NUMERIQUE", List.of("cap", "heading", "direction", "orientation")),
            new AliasRule("accelerometre", "NUMERIQUE", List.of("acceleration", "accel", "accelerometre")),
            new AliasRule("batterie", "NUMERIQUE", List.of("batterie", "battery", "niveau_batterie", "battery_level")),
            new AliasRule("batterie_etat", "CHAINE", List.of("batterie_etat", "battery_state", "etat_charge", "charging_state")),
            new AliasRule("reseau_type", "CHAINE", List.of("reseau", "network", "connexion", "network_type"))
    );

    /** Default interval emitted when a caller does not supply one, in seconds. */
    public static final int DEFAULT_TRANSMISSION_INTERVAL_SECONDS = 30;

    public static Map<String, Object> build(
            UUID objectId,
            String objectName,
            String lienEnvoi,
            List<ParameterSource> parameters
    ) {
        return build(objectId, objectName, lienEnvoi, parameters, MOBILE_QR_CONSUMER_KIND,
                DEFAULT_TRANSMISSION_INTERVAL_SECONDS, Instant.now());
    }

    public static Map<String, Object> build(
            UUID objectId,
            String objectName,
            String lienEnvoi,
            List<ParameterSource> parameters,
            String deviceKind
    ) {
        return build(objectId, objectName, lienEnvoi, parameters, deviceKind,
                DEFAULT_TRANSMISSION_INTERVAL_SECONDS, Instant.now());
    }

    public static Map<String, Object> build(
            UUID objectId,
            String objectName,
            String lienEnvoi,
            List<ParameterSource> parameters,
            Instant generatedAt
    ) {
        return build(objectId, objectName, lienEnvoi, parameters, MOBILE_QR_CONSUMER_KIND,
                DEFAULT_TRANSMISSION_INTERVAL_SECONDS, generatedAt);
    }

    public static Map<String, Object> build(
            UUID objectId,
            String objectName,
            String lienEnvoi,
            List<ParameterSource> parameters,
            String deviceKind,
            Instant generatedAt
    ) {
        return build(objectId, objectName, lienEnvoi, parameters, deviceKind,
                DEFAULT_TRANSMISSION_INTERVAL_SECONDS, generatedAt);
    }

    /**
     * Builds the QR payload with the device transmission interval (L6).
     *
     * <p>The interval is mandatory in the payload: without it the mobile app
     * silently keeps its local frequency, so the operator's intent is lost.
     * A non-positive or absent value falls back on
     * {@link #DEFAULT_TRANSMISSION_INTERVAL_SECONDS}.</p>
     */
    public static Map<String, Object> build(
            UUID objectId,
            String objectName,
            String lienEnvoi,
            List<ParameterSource> parameters,
            String deviceKind,
            int transmissionIntervalSeconds
    ) {
        return build(objectId, objectName, lienEnvoi, parameters, deviceKind,
                transmissionIntervalSeconds, Instant.now());
    }

    public static Map<String, Object> build(
            UUID objectId,
            String objectName,
            String lienEnvoi,
            List<ParameterSource> parameters,
            String deviceKind,
            int transmissionIntervalSeconds,
            Instant generatedAt
    ) {
        MobileQrResolution resolution = resolveMappings(parameters);
        String resolvedDeviceKind = deviceKind == null || deviceKind.isBlank()
                ? MOBILE_QR_CONSUMER_KIND
                : deviceKind.trim();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("v", VERSION);
        payload.put("schema", SCHEMA);
        payload.put("generatedAt", generatedAt.toString());

        Map<String, Object> objet = new LinkedHashMap<>();
        objet.put("id", objectId.toString());
        objet.put("nom", resolveObjectName(objectId, objectName));
        payload.put("objet", objet);

        // Décision A8 : le mobile refuse tout QR dont le dispositif cible n'est
        // pas `mobile_app`. Le type est donc porté explicitement par le payload.
        Map<String, Object> dispositif = new LinkedHashMap<>();
        dispositif.put("typeAppareil", resolvedDeviceKind);
        dispositif.put("appairage", MOBILE_QR_CONSUMER_KIND.equals(resolvedDeviceKind)
                ? "qr_code"
                : "hardware_provisioning");
        payload.put("dispositif", dispositif);

        payload.put("lienEnvoi", lienEnvoi);
        // L6 : l'intervalle est toujours porte par le payload, il n'est plus
        // optionnel cote application web. Le mobile l'applique sans le modifier.
        payload.put("transmissionIntervalSeconds",
                transmissionIntervalSeconds > 0
                        ? transmissionIntervalSeconds
                        : DEFAULT_TRANSMISSION_INTERVAL_SECONDS);
        payload.put("capteursCatalogue", resolution.catalogue());
        payload.put("capteursFictifs", resolution.fictifs());
        return payload;
    }

    static MobileQrResolution resolveMappings(List<ParameterSource> parameters) {
        List<Map<String, Object>> catalogue = new ArrayList<>();
        List<Map<String, Object>> fictifs = new ArrayList<>();
        Set<String> usedCapteurIds = new HashSet<>();
        List<PendingParam> unmatched = new ArrayList<>();

        for (ParameterSource source : parameters) {
            String mobileType = toMobileType(source.type());
            String explicitId = source.capteurMobileId();

            if (explicitId != null
                    && MOBILE_CATALOG_SENSOR_IDS.contains(explicitId)
                    && !usedCapteurIds.contains(explicitId)) {
                String catalogType = getCatalogSensorType(explicitId);
                if (catalogType != null && catalogType.equals(mobileType)) {
                    usedCapteurIds.add(explicitId);
                    catalogue.add(buildCatalogueEntry(source, explicitId, mobileType));
                    continue;
                }
            }

            String normalizedName = normalizeParametreNom(source.name());
            String capteurId = findAliasMatch(normalizedName, mobileType);
            if (capteurId != null && !usedCapteurIds.contains(capteurId)) {
                usedCapteurIds.add(capteurId);
                catalogue.add(buildCatalogueEntry(source, capteurId, mobileType));
                continue;
            }

            unmatched.add(new PendingParam(source, normalizedName, mobileType));
        }

        Map<String, List<PendingParam>> unmatchedByType = new HashMap<>();
        for (PendingParam entry : unmatched) {
            unmatchedByType.computeIfAbsent(entry.mobileType(), ignored -> new ArrayList<>()).add(entry);
        }

        for (Map.Entry<String, List<PendingParam>> bucket : unmatchedByType.entrySet()) {
            List<PendingParam> entries = bucket.getValue();
            if (entries.size() != 1) {
                continue;
            }
            String defaultCapteurId = TYPE_UNIQUE_CATALOG_BY_MOBILE_TYPE.get(bucket.getKey());
            if (defaultCapteurId == null || usedCapteurIds.contains(defaultCapteurId)) {
                continue;
            }

            PendingParam entry = entries.get(0);
            usedCapteurIds.add(defaultCapteurId);
            catalogue.add(buildCatalogueEntry(entry.source(), defaultCapteurId, entry.mobileType()));
            unmatched.remove(entry);
        }

        for (PendingParam entry : unmatched) {
            fictifs.add(buildFictifEntry(entry.source(), entry.mobileType()));
        }

        return new MobileQrResolution(catalogue, fictifs);
    }

    static String normalizeParametreNom(String nom) {
        if (nom == null) {
            return "";
        }
        String normalized = Normalizer.normalize(nom, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("[\\s-]+", "_");
        return normalized;
    }

    private static String resolveObjectName(UUID objectId, String objectName) {
        if (objectName != null && !objectName.isBlank()) {
            return objectName.trim();
        }
        return objectId.toString().substring(0, 8);
    }

    private static String toMobileType(ParameterType type) {
        return switch (type) {
            case NUMERIC -> "NUMERIQUE";
            case STRING -> "CHAINE";
            case GEOSPATIAL -> "GEOSPATIAL";
        };
    }

    private static String getCatalogSensorType(String capteurId) {
        return CATALOG_ALIAS_RULES.stream()
                .filter(rule -> rule.capteurId().equals(capteurId))
                .map(AliasRule::mobileType)
                .findFirst()
                .orElse(null);
    }

    private static String findAliasMatch(String normalizedNom, String mobileType) {
        for (AliasRule rule : CATALOG_ALIAS_RULES) {
            if (!rule.mobileType().equals(mobileType) || !MOBILE_CATALOG_SENSOR_IDS.contains(rule.capteurId())) {
                continue;
            }
            if (rule.aliases().contains(normalizedNom)) {
                return rule.capteurId();
            }
        }
        return null;
    }

    private static Map<String, Object> buildCatalogueEntry(
            ParameterSource source,
            String capteurId,
            String mobileType
    ) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("capteurId", capteurId);
        entry.put("parametreId", source.id().toString());
        entry.put("parametreNom", source.name());
        entry.put("type", mobileType);
        entry.put("activer", true);
        putExtras(entry, source);
        return entry;
    }

    private static Map<String, Object> buildFictifEntry(ParameterSource source, String mobileType) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("parametreId", source.id().toString());
        entry.put("parametreNom", source.name());
        entry.put("type", mobileType);
        entry.put("activer", true);
        putExtras(entry, source);
        return entry;
    }

    private static void putExtras(Map<String, Object> entry, ParameterSource source) {
        if (source.unite() != null) {
            entry.put("unite", source.unite());
        }
        if (!source.valeursPossibles().isEmpty()) {
            entry.put("valeursPossibles", source.valeursPossibles());
        }
        Map<String, Object> limites = source.limites().toJson();
        if (!limites.isEmpty()) {
            entry.put("limites", limites);
        }
    }

    record MobileQrResolution(List<Map<String, Object>> catalogue, List<Map<String, Object>> fictifs) {
    }
}
