package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.EnsurePersonalPlatformUseCase;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.CompteParticulierV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ComptePlateformeV1;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Builds SuperAdmin account listings from core persistence.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1AdminQueryService {

    private final PlatformPersistencePort platform_persistence_port;
    private final PlatformObjectPersistencePort object_persistence_port;
    private final UserPersistencePort user_persistence_port;
    private final GetActiveSubscriptionUseCase get_active_subscription_use_case;
    private final EnsurePersonalPlatformUseCase ensure_personal_platform_use_case;

    public V1AdminQueryService(
            PlatformPersistencePort platform_persistence_port,
            PlatformObjectPersistencePort object_persistence_port,
            UserPersistencePort user_persistence_port,
            GetActiveSubscriptionUseCase get_active_subscription_use_case,
            EnsurePersonalPlatformUseCase ensure_personal_platform_use_case
    ) {
        this.platform_persistence_port = platform_persistence_port;
        this.object_persistence_port = object_persistence_port;
        this.user_persistence_port = user_persistence_port;
        this.get_active_subscription_use_case = get_active_subscription_use_case;
        this.ensure_personal_platform_use_case = ensure_personal_platform_use_case;
    }

    public List<ComptePlateformeV1> listPlateformes() {
        return platform_persistence_port.findAll().stream()
                .filter(p -> user_persistence_port.findById(p.developer_id())
                        .map(user -> user.role() == UserRole.DEVELOPER)
                        .orElse(false))
                .map(this::toComptePlateforme)
                .toList();
    }

    public List<CompteParticulierV1> listParticuliers() {
        return user_persistence_port.findAllByRole(UserRole.INDIVIDUAL).stream()
                .map(this::toCompteParticulier)
                .toList();
    }

    public ComptePlateformeV1 toComptePlateforme(Platform platform) {
        UserAccount developer = user_persistence_port.findById(platform.developer_id()).orElseThrow();
        String plan_nom = get_active_subscription_use_case.getActiveSubscription(developer.id())
                .map(Subscription::name)
                .orElse("Gratuit");
        return new ComptePlateformeV1(
                platform.id(),
                platform.name(),
                developer.email(),
                plan_nom,
                platform.isActive() && developer.isActive(),
                developer.isSuspended(),
                developer.suspensionReason(),
                1,
                object_persistence_port.countByPlatformId(platform.id()),
                platform.created_at()
        );
    }

    public CompteParticulierV1 toCompteParticulier(UserAccount user) {
        UUID platform_id = ensure_personal_platform_use_case.ensurePersonalPlatform(user.id()).id();
        String plan_nom = get_active_subscription_use_case.getActiveSubscription(user.id())
                .map(Subscription::name)
                .orElse("Gratuit");
        return new CompteParticulierV1(
                user.id(),
                user.firstName(),
                user.lastName(),
                user.email(),
                plan_nom,
                user.isActive(),
                user.isSuspended(),
                user.suspensionReason(),
                object_persistence_port.countByPlatformId(platform_id),
                user.createdAt()
        );
    }

    public UUID developerIdForPlatform(UUID platform_id) {
        return platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new IllegalArgumentException("Plateforme introuvable."))
                .developer_id();
    }
}
