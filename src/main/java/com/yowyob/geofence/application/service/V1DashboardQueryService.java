package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AppareilInactifV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.InscriptionRecenteV1;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Dashboard list queries for OrgAdmin and SuperAdmin home screens.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1DashboardQueryService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    private final PlatformPersistencePort platform_persistence_port;
    private final PlatformObjectPersistencePort object_persistence_port;
    private final DevicePersistencePort device_persistence_port;
    private final ParameterPersistencePort parameter_persistence_port;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;
    private final UserPersistencePort user_persistence_port;
    private final GetActiveSubscriptionUseCase get_active_subscription_use_case;

    public V1DashboardQueryService(
            PlatformPersistencePort platform_persistence_port,
            PlatformObjectPersistencePort object_persistence_port,
            DevicePersistencePort device_persistence_port,
            ParameterPersistencePort parameter_persistence_port,
            ParameterMeasurementPersistencePort measurement_persistence_port,
            UserPersistencePort user_persistence_port,
            GetActiveSubscriptionUseCase get_active_subscription_use_case
    ) {
        this.platform_persistence_port = platform_persistence_port;
        this.object_persistence_port = object_persistence_port;
        this.device_persistence_port = device_persistence_port;
        this.parameter_persistence_port = parameter_persistence_port;
        this.measurement_persistence_port = measurement_persistence_port;
        this.user_persistence_port = user_persistence_port;
        this.get_active_subscription_use_case = get_active_subscription_use_case;
    }

    public List<AppareilInactifV1> listInactiveDevices(UUID platform_id, Integer limit) {
        int effective_limit = normalizeLimit(limit);
        Platform platform = platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new IllegalArgumentException("Plateforme introuvable."));
        UUID developer_id = platform.developer_id();

        List<AppareilInactifV1> devices = new ArrayList<>();
        for (PlatformObject object : object_persistence_port.findAllByPlatformId(platform_id)) {
            for (Device device : device_persistence_port.findAllByObjectId(object.id())) {
                if (device.isActive()) {
                    continue;
                }
                devices.add(new AppareilInactifV1(
                        device.id(),
                        device.name(),
                        object.id(),
                        object.name(),
                        developer_id,
                        latestMeasurementAt(object.id()).orElse(null),
                        device.updated_at()
                ));
            }
        }

        return devices.stream()
                .sorted(Comparator.comparing(
                        AppareilInactifV1::inactifDepuis,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .limit(effective_limit)
                .toList();
    }

    public List<InscriptionRecenteV1> listRecentRegistrations(Integer limit) {
        int effective_limit = normalizeLimit(limit);
        List<InscriptionRecenteV1> entries = new ArrayList<>();

        List<Platform> recent_platforms = platform_persistence_port.findAll().stream()
                .sorted(Comparator.comparing(Platform::created_at).reversed())
                .toList();
        for (Platform platform : recent_platforms) {
            if (entries.size() >= effective_limit) {
                break;
            }
            UserAccount developer = user_persistence_port.findById(platform.developer_id()).orElseThrow();
            if (developer.role() != UserRole.DEVELOPER) {
                continue; // « Espace personnel » d'un particulier, déjà listé plus bas
            }
            String plan = get_active_subscription_use_case.getActiveSubscription(developer.id())
                    .map(Subscription::name)
                    .orElse("Gratuit");
            entries.add(new InscriptionRecenteV1(
                    platform.id(),
                    "plateforme",
                    platform.name(),
                    developer.email(),
                    plan,
                    platform.created_at(),
                    developer.isSuspended() ? "suspendu" : "actif"
            ));
        }

        for (UserAccount user : user_persistence_port.findRecentByRole(UserRole.INDIVIDUAL, effective_limit)) {
            String plan = get_active_subscription_use_case.getActiveSubscription(user.id())
                    .map(Subscription::name)
                    .orElse("Gratuit");
            entries.add(new InscriptionRecenteV1(
                    user.id(),
                    "particulier",
                    user.firstName() + " " + user.lastName(),
                    user.email(),
                    plan,
                    user.createdAt(),
                    user.isSuspended() ? "suspendu" : "actif"
            ));
        }

        return entries.stream()
                .sorted(Comparator.comparing(InscriptionRecenteV1::date).reversed())
                .limit(effective_limit)
                .toList();
    }

    private Optional<Instant> latestMeasurementAt(UUID object_id) {
        Instant latest = null;
        for (ObjectParameter parameter : parameter_persistence_port.findAllByObjectId(object_id)) {
            Optional<ParameterMeasurement> measurement = measurement_persistence_port
                    .findLatestByParameterId(parameter.id());
            if (measurement.isPresent()) {
                Instant recorded_at = measurement.get().recordedAt();
                if (latest == null || recorded_at.isAfter(latest)) {
                    latest = recorded_at;
                }
            }
        }
        return Optional.ofNullable(latest);
    }

    private static int normalizeLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }
}
