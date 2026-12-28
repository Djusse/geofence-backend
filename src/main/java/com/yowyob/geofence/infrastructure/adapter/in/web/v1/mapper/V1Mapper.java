package com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper;

import java.util.Map;
import com.yowyob.geofence.domain.model.ParameterDetails;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertStatus;
import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.KernelActor;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.model.TrendRule;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AlerteV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AppareilV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ConfigurationChaineV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ConfigurationGeospatialV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.MesureV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ObjetSurveilleV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PhotoObjetV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametreChaineCompletV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametreGeospatialCompletV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametreNumeriqueCompletV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametreV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlageHoraireV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PreferencesUtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RegleTendanceV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RegleZoneV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.SeuilDynamiqueV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.SeuilSimpleV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.TrajetPredefiniV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.UtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ZoneCercleV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ZonePolygoneV1;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;
import org.locationtech.jts.geom.Coordinate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Maps domain models to {@code /v1} French camelCase DTOs.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class V1Mapper {

    private V1Mapper() {
    }

    public static String deriveUsernameFromEmail(String email) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        int at_index = normalized.indexOf('@');
        return at_index > 0 ? normalized.substring(0, at_index) : normalized;
    }

    public static UserRole roleFromInscription(boolean is_plateforme) {
        return is_plateforme ? UserRole.DEVELOPER : UserRole.INDIVIDUAL;
    }

    public static UtilisateurV1 toUtilisateur(UserAccount user, UUID platform_id) {
        return toUtilisateur(user, platform_id, Optional.empty());
    }

    /**
     * Maps a {@link UserAccount} to {@link UtilisateurV1}, optionally enriched with
     * live data from the Kernel actor profile.
     *
     * @param user       the local Yowfencer user account
     * @param platform_id the resolved active platform identifier
     * @param kernel_actor optional Kernel actor data for enrichment
     * @return the populated V1 DTO
     */
    public static UtilisateurV1 toUtilisateur(
            UserAccount user,
            UUID platform_id,
            Optional<KernelActor> kernel_actor
    ) {
        KernelActor actor = kernel_actor.orElse(null);
        return new UtilisateurV1(
                user.id(),
                user.email(),
                user.firstName(),
                user.lastName(),
                JwtTokenProvider.toV1Role(user.role()),
                platform_id,
                toPreferences(user),
                user.createdAt(),
                user.updatedAt(),
                user.lastLoginAt(),
                user.getPhotoPath() == null ? null : "/media/object-images/" + user.getPhotoPath(),
                // Kernel enrichment — null when actor is absent
                actor != null ? actor.isVerified() : null,
                actor != null ? actor.isActive() : null,
                actor != null ? actor.isAvailable() : null,
                actor != null ? actor.niu() : null,
                actor != null ? actor.tradeRegistryNumber() : null,
                actor != null ? actor.website() : null,
                actor != null ? actor.contactPhone() : null,
                actor != null ? actor.privateAddress() : null,
                actor != null ? actor.businessAddress() : null,
                actor != null ? actor.biography() : null
        );
    }

    public static PreferencesUtilisateurV1 toPreferences(UserAccount user) {
        return new PreferencesUtilisateurV1(
                user.getLocale(),
                user.getTimezone(),
                user.isEmailNotifications(),
                user.isDailySummary(),
                user.getTheme()
        );
    }

    public static ObjetSurveilleV1 toObjet(
            PlatformObject object,
            UUID owner_user_id,
            String description,
            String object_type,
            Instant derniere_mesure_at,
            List<ObjectParameter> parametres,
            List<Device> appareils,
            List<PhotoObjetV1> photos,
            boolean include_nested,
            Map<UUID, ParameterDetails> details
    ) {
        return new ObjetSurveilleV1(
                object.id(),
                object.name(),
                description != null ? description : object.description(),
                object_type != null ? object_type : object.objectType(),
                owner_user_id,
                object.external_user_id(),
                object.platform_id(),
                toStatutObjet(object.isActive()),
                object.created_at(),
                object.updated_at(),
                derniere_mesure_at,
                include_nested ? parametres.stream().map(p -> toParametre(p, details.getOrDefault(p.id(), ParameterDetails.NONE))).toList() : List.of(),
                include_nested ? appareils.stream().map(d -> toAppareil(d, derniere_mesure_at)).toList() : List.of(),
                photos != null ? photos : List.of()
        );
    }

    public static ParametreV1 toParametre(ObjectParameter parameter, ParameterDetails details) {
        return new ParametreV1(
                parameter.id(),
                parameter.name(),
                parameter.parameter_type().name(),
                details.unit(),
                details.sensorId(),
                parameter.last_value(),
                parameter.updated_at()
        );
    }

    // -------------------------------------------------------------------------
    // Complete parameter mappers (include rules / configuration)
    // -------------------------------------------------------------------------

    /**
     * Maps a NumericParameter with all its rules to the complete V1 DTO.
     * Several kinds of rules (simple, dynamic, trend) may be combined.
     */
    public static ParametreNumeriqueCompletV1 toParametreNumeriqueComplet(
            NumericParameter parameter,
            Optional<SimpleThresholdRule> simpleRule,
            Optional<DynamicThresholdRule> dynamicRule,
            Optional<TrendRule> trendRule,
            ParameterDetails details
    ) {
        List<Object> regles = new ArrayList<>();

        simpleRule.ifPresent(r -> {
            // A SimpleThresholdRule can produce up to 2 SeuilSimpleV1 (one min, one max)
            if (r.alertIfBelow() && r.minThreshold() != null) {
                regles.add(new SeuilSimpleV1(
                        "SEUIL_SIMPLE", r.id(), r.numericParameterId(),
                        "min", r.minThreshold(), "critique", true,
                        r.createdAt(), r.updatedAt()
                ));
            }
            if (r.alertIfAbove() && r.maxThreshold() != null) {
                regles.add(new SeuilSimpleV1(
                        "SEUIL_SIMPLE", r.id(), r.numericParameterId(),
                        "max", r.maxThreshold(), "critique", true,
                        r.createdAt(), r.updatedAt()
                ));
            }
        });

        dynamicRule.ifPresent(r -> {
            List<PlageHoraireV1> plages = r.timeSlots().stream()
                    .map(ts -> new PlageHoraireV1(
                            ts.startTime().toString(),
                            ts.endTime().toString(),
                            ts.alertIfBelow() ? ts.minThreshold() : null,
                            ts.alertIfAbove() ? ts.maxThreshold() : null
                    ))
                    .toList();
            regles.add(new SeuilDynamiqueV1(
                    "SEUIL_DYNAMIQUE", r.id(), r.numericParameterId(),
                    plages, "critique", true,
                    r.createdAt(), r.updatedAt()
            ));
        });

        trendRule.ifPresent(r -> regles.add(new RegleTendanceV1(
                "TENDANCE", r.id(), r.numericParameterId(),
                r.trendType().name().toLowerCase(Locale.ROOT),
                r.percentage(),
                r.durationMinutes() * 60,  // convert minutes -> seconds for frontend
                "critique", true,
                r.createdAt(), r.updatedAt()
        )));

        return new ParametreNumeriqueCompletV1(
                parameter.id(),
                parameter.name(),
                parameter.parameter_type().name(),
                details.unit(),
                details.sensorId(),
                regles,
                null,          // description not yet in domain model
                true,          // isActive not yet in domain model
                parameter.last_value(),
                parameter.created_at(),
                parameter.updated_at()
        );
    }

    /**
     * Maps a GeospatialParameter with all its zone/route rules to the complete V1 DTO.
     *
     * <p>Every configured circle and polygon zone is exposed with the name it was created with
     * (falling back to a generic label only when the caller stored no name).</p>
     */
    public static ParametreGeospatialCompletV1 toParametreGeospatialComplet(
            GeospatialParameter parameter,
            List<CircleZoneRule> circleRules,
            List<PolygonZoneRule> polygonRules,
            Optional<PredefinedRoute> routeRule,
            ParameterDetails details
    ) {
        List<ZoneCercleV1> zonesCercle = new ArrayList<>();
        List<ZonePolygoneV1> zonesPolygone = new ArrayList<>();
        TrajetPredefiniV1 trajet = null;

        List<CircleZoneRule> circles = circleRules == null ? List.of() : circleRules;
        for (CircleZoneRule r : circles) {
            String zoneType = mapZoneRuleType(r.zoneRuleType());
            List<RegleZoneV1> regles = List.of(new RegleZoneV1(zoneType, "ALERTE", "critique"));
            double[] coords = { r.center().getX(), r.center().getY() }; // [lng, lat]
            zonesCercle.add(new ZoneCercleV1(
                    r.id(),
                    zoneName(r.name(), "Zone circulaire"),
                    new ZoneCercleV1.CentrePointV1("Point", coords),
                    r.radiusMeters(),
                    regles,
                    true,
                    r.createdAt(),
                    r.updatedAt()
            ));
        }

        List<PolygonZoneRule> polygons = polygonRules == null ? List.of() : polygonRules;
        for (PolygonZoneRule r : polygons) {
            String zoneType = mapZoneRuleType(r.zoneRuleType());
            List<RegleZoneV1> regles = List.of(new RegleZoneV1(zoneType, "ALERTE", "critique"));
            Coordinate[] jtsCoords = r.area().getExteriorRing().getCoordinates();
            List<double[]> ring = new ArrayList<>();
            for (Coordinate c : jtsCoords) {
                ring.add(new double[]{ c.x, c.y });
            }
            zonesPolygone.add(new ZonePolygoneV1(
                    r.id(),
                    zoneName(r.name(), "Zone polygonale"),
                    new ZonePolygoneV1.PolygoneV1("Polygon", List.of(ring)),
                    regles,
                    true,
                    r.createdAt(),
                    r.updatedAt()
            ));
        }

        if (routeRule.isPresent()) {
            PredefinedRoute r = routeRule.get();
            Coordinate[] jtsCoords = r.path().getCoordinates();
            List<double[]> points = new ArrayList<>();
            for (Coordinate c : jtsCoords) {
                points.add(new double[]{ c.x, c.y });
            }
            trajet = new TrajetPredefiniV1(
                    r.id(),
                    r.name(),
                    new TrajetPredefiniV1.LigneV1("LineString", points),
                    r.toleranceMeters(),
                    r.active(),
                    r.createdAt(),
                    r.updatedAt()
            );
        }

        ConfigurationGeospatialV1 configuration = new ConfigurationGeospatialV1(
                zonesCercle, zonesPolygone, trajet
        );

        return new ParametreGeospatialCompletV1(
                parameter.id(),
                parameter.name(),
                parameter.parameter_type().name(),
                configuration,
                details.unit(),
                details.sensorId(),
                null,   // description not yet in domain model
                true,   // isActive not yet in domain model
                parameter.last_value(),
                parameter.created_at(),
                parameter.updated_at()
        );
    }

    /**
     * Maps a StringParameter with all its possible values to the complete V1 DTO.
     */
    public static ParametreChaineCompletV1 toParametreChaineComplet(
            StringParameter parameter,
            List<PossibleValue> possibleValues,
            ParameterDetails details
    ) {
        List<String> valeursAutorisees = possibleValues.stream()
                .map(PossibleValue::value)
                .toList();
        List<String> valeursDeclenchantes = possibleValues.stream()
                .filter(PossibleValue::triggersAlert)
                .map(PossibleValue::value)
                .toList();

        ConfigurationChaineV1 configuration = new ConfigurationChaineV1(
                valeursAutorisees, valeursDeclenchantes, "critique"
        );

        return new ParametreChaineCompletV1(
                parameter.id(),
                parameter.name(),
                parameter.parameter_type().name(),
                configuration,
                details.unit(),
                details.sensorId(),
                null,   // description not yet in domain model
                true,   // isActive not yet in domain model
                parameter.last_value(),
                parameter.created_at(),
                parameter.updated_at()
        );
    }

    /**
     * Maps domain ZoneRuleType to frontend-compatible string.
     * INTERDITE_SORTIE → "SORTIE" (alert when exiting)
     * INTERDITE_ENTREE → "ENTREE" (alert when entering)
     */
    private static String zoneName(String name, String fallback) {
        return name == null || name.isBlank() ? fallback : name;
    }

    private static String mapZoneRuleType(ZoneRuleType zoneRuleType) {
        return switch (zoneRuleType) {
            case INTERDITE_SORTIE -> "SORTIE";
            case INTERDITE_ENTREE -> "ENTREE";
        };
    }

    public static AppareilV1 toAppareil(Device device, Instant derniere_mesure_at) {
        return new AppareilV1(
                device.id(),
                device.object_id(),
                device.name(),
                device.type().wireValue(),
                device.transmission_interval_seconds(),
                device.api_key(),
                device.isActive() ? "actif" : "inactif",
                derniere_mesure_at,
                device.created_at(),
                device.updated_at()
        );
    }

    public static AlerteV1 toAlerte(Alert alert) {
        return new AlerteV1(
                alert.id(),
                alert.objectId(),
                alert.parameterId(),
                alert.parameterName(),
                alert.parameterType() == null ? null : alert.parameterType().name(),
                alert.platformId(),
                toSeveriteV1(alert.severity()),
                alert.message(),
                alert.triggeringValue(),
                alert.status() == AlertStatus.READ,
                alert.createdAt(),
                alert.readAt()
        );
    }

    public static String toStatutObjet(boolean active) {
        return active ? "actif" : "inactif";
    }

    public static String toSeveriteV1(Severity severity) {
        return switch (severity) {
            case INFO -> "info";
            case WARNING -> "critique";
            case CRITICAL -> "critique";
        };
    }

    public static Severity fromSeveriteV1(String severite) {
        return switch (severite) {
            case "info" -> Severity.INFO;
            case "avertissement" -> Severity.WARNING;
            case "critique" -> Severity.CRITICAL;
            default -> throw new IllegalArgumentException("Sévérité inconnue: " + severite);
        };
    }

    public static MesureV1 toMesure(ParameterMeasurement measurement, UUID object_id, UUID device_id) {
        Object valeur = switch (measurement.parameterType()) {
            case NUMERIC -> measurement.numericValue();
            case STRING -> measurement.stringValue();
            case GEOSPATIAL -> measurement.rawJson();
        };
        return new MesureV1(
                measurement.id(),
                measurement.parameterId(),
                object_id,
                device_id,
                valeur,
                measurement.recordedAt(),
                "normal"
        );
    }
}
