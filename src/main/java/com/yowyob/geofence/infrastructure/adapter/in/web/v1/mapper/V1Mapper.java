package com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertStatus;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AlerteV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AppareilV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.MesureV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ObjetSurveilleV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametreV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PreferencesUtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.UtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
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
                user.lastLoginAt()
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
            boolean include_nested
    ) {
        return new ObjetSurveilleV1(
                object.id(),
                object.name(),
                description != null ? description : object.description(),
                object_type != null ? object_type : object.objectType(),
                owner_user_id,
                object.platform_id(),
                toStatutObjet(object.isActive()),
                object.created_at(),
                object.updated_at(),
                derniere_mesure_at,
                include_nested ? parametres.stream().map(V1Mapper::toParametre).toList() : List.of(),
                include_nested ? appareils.stream().map(V1Mapper::toAppareil).toList() : List.of()
        );
    }

    public static ParametreV1 toParametre(ObjectParameter parameter) {
        return new ParametreV1(
                parameter.id(),
                parameter.name(),
                parameter.parameter_type().name(),
                parameter.last_value(),
                parameter.updated_at()
        );
    }

    public static AppareilV1 toAppareil(Device device) {
        return new AppareilV1(
                device.id(),
                device.object_id(),
                device.name(),
                "GENERIC",
                device.api_key(),
                device.isActive() ? "actif" : "inactif",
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
            case WARNING -> "avertissement";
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
