package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.SubscriptionNotFoundException;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.in.SubscribeUserUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.EntreeHistoriqueAbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LimitesPlanV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlanAbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.UtilisationAbonnementV1;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Builds {@code /v1} subscription responses from core subscription data.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1AbonnementService {

    private final GetActiveSubscriptionUseCase get_active_subscription_use_case;
    private final SubscribeUserUseCase subscribe_user_use_case;
    private final V1PlansCatalog v1_plans_catalog;
    private final V1PlatformContextService v1_platform_context_service;
    private final PlatformPersistencePort platform_persistence_port;
    private final PlatformObjectPersistencePort object_persistence_port;
    private final ParameterPersistencePort parameter_persistence_port;
    private final DevicePersistencePort device_persistence_port;
    private final ManageAlertsUseCase manage_alerts_use_case;
    private final SubscriptionPersistencePort subscription_persistence_port;
    private final ApiUsageCounter api_usage_counter;

    public V1AbonnementService(
            GetActiveSubscriptionUseCase get_active_subscription_use_case,
            SubscribeUserUseCase subscribe_user_use_case,
            V1PlansCatalog v1_plans_catalog,
            V1PlatformContextService v1_platform_context_service,
            PlatformPersistencePort platform_persistence_port,
            PlatformObjectPersistencePort object_persistence_port,
            ParameterPersistencePort parameter_persistence_port,
            DevicePersistencePort device_persistence_port,
            ManageAlertsUseCase manage_alerts_use_case,
            SubscriptionPersistencePort subscription_persistence_port,
            ApiUsageCounter api_usage_counter
    ) {
        this.get_active_subscription_use_case = get_active_subscription_use_case;
        this.subscribe_user_use_case = subscribe_user_use_case;
        this.v1_plans_catalog = v1_plans_catalog;
        this.v1_platform_context_service = v1_platform_context_service;
        this.platform_persistence_port = platform_persistence_port;
        this.object_persistence_port = object_persistence_port;
        this.parameter_persistence_port = parameter_persistence_port;
        this.device_persistence_port = device_persistence_port;
        this.manage_alerts_use_case = manage_alerts_use_case;
        this.subscription_persistence_port = subscription_persistence_port;
        this.api_usage_counter = api_usage_counter;
    }

    public AbonnementV1 getAbonnement(UUID user_id, UserRole role, UUID jwt_platform_id) {
        return getAbonnement(user_id, role, jwt_platform_id, null);
    }

    public AbonnementV1 getAbonnement(UUID user_id, UserRole role, UUID jwt_platform_id, String userToken) {
        Subscription subscription = get_active_subscription_use_case.getActiveSubscription(user_id, userToken)
                .orElseThrow(() -> new SubscriptionNotFoundException("No active subscription found for user: " + user_id));
        PlanAbonnementV1 plan = resolvePlan(subscription, role);
        UtilisationAbonnementV1 utilisation = computeUtilisation(user_id, role, jwt_platform_id);
        return toAbonnement(subscription, plan, utilisation);
    }

    public AbonnementV1 changerPlan(
            UUID user_id,
            UserRole role,
            UUID jwt_platform_id,
            String nouveau_plan_id
    ) {
        PlanAbonnementV1 plan = v1_plans_catalog.findById(nouveau_plan_id)
                .orElseThrow(() -> new IllegalArgumentException("Plan inconnu: " + nouveau_plan_id));
        if (!plan.estActif()) {
            throw new IllegalArgumentException("Ce plan n'est plus disponible: " + nouveau_plan_id);
        }
        Instant expiration = Instant.now().plusSeconds(30L * 24 * 3600);
        Subscription subscription;
        if (role == UserRole.INDIVIDUAL) {
            subscription = subscribe_user_use_case.subscribeIndividual(
                    user_id,
                    plan.nom(),
                    plan.prix(),
                    plan.devise(),
                    expiration,
                    limitOrDefault(plan.limites().maxObjets(), 5),
                    limitOrDefault(plan.limites().maxParametresParObjet(), 3)
            );
        } else if (role == UserRole.DEVELOPER) {
            subscription = subscribe_user_use_case.subscribeDeveloper(
                    user_id,
                    plan.nom(),
                    plan.prix(),
                    plan.devise(),
                    expiration,
                    limitOrDefault(plan.limites().maxObjets(), 5),
                    limitOrDefault(plan.limites().maxParametresParObjet(), 3)
            );
        } else {
            throw new IllegalArgumentException("Les super administrateurs n'ont pas d'abonnement.");
        }
        UtilisationAbonnementV1 utilisation = computeUtilisation(user_id, role, jwt_platform_id);
        return toAbonnement(subscription, plan, utilisation);
    }

    public List<EntreeHistoriqueAbonnementV1> getHistorique(UUID user_id, UserRole role) {
        List<Subscription> subscriptions = subscription_persistence_port.findAllByUserId(user_id).stream()
                .sorted(Comparator.comparing(Subscription::createdAt))
                .toList();
        if (subscriptions.size() < 2) {
            return List.of();
        }
        List<EntreeHistoriqueAbonnementV1> historique = new ArrayList<>();
        for (int index = 1; index < subscriptions.size(); index++) {
            Subscription previous = subscriptions.get(index - 1);
            Subscription current = subscriptions.get(index);
            historique.add(new EntreeHistoriqueAbonnementV1(
                    current.id(),
                    current.id(),
                    resolvePlanId(previous, role),
                    resolvePlanId(current, role),
                    "Changement de plan",
                    current.createdAt()
            ));
        }
        historique.sort(Comparator.comparing(EntreeHistoriqueAbonnementV1::changedAt).reversed());
        return historique;
    }

    private String resolvePlanId(Subscription subscription, UserRole role) {
        return resolvePlan(subscription, role).id();
    }

    private PlanAbonnementV1 resolvePlan(Subscription subscription, UserRole role) {
        // Un plan désactivé reste valable pour ses abonnés actuels (findForSubscription).
        return v1_plans_catalog.findForSubscription(subscription.name(), planType(role))
                .orElseGet(() -> defaultOrOwnPlan(subscription, role));
    }

    /**
     * Plan par défaut du catalogue ; si le catalogue n'en contient aucun (base vidée, plans tous
     * supprimés ou désactivés), un plan synthétique est construit à partir des limites portées
     * par l'abonnement, afin que {@code GET /v1/abonnement} ne réponde jamais 500.
     */
    private PlanAbonnementV1 defaultOrOwnPlan(Subscription subscription, UserRole role) {
        int objects = -1;
        int parameters = -1;
        if (subscription instanceof com.yowyob.geofence.domain.model.DeveloperSubscription developer) {
            objects = developer.maxObjectsPerPlatform() != null ? developer.maxObjectsPerPlatform() : -1;
            parameters = developer.maxParametersPerObject() != null ? developer.maxParametersPerObject() : -1;
        } else if (subscription instanceof com.yowyob.geofence.domain.model.IndividualSubscription individual) {
            objects = individual.maxObjects() != null ? individual.maxObjects() : -1;
            parameters = individual.maxParametersPerObject() != null ? individual.maxParametersPerObject() : -1;
        }
        PlanAbonnementV1 base;
        try {
            base = role == UserRole.DEVELOPER
                    ? v1_plans_catalog.defaultForPlateforme()
                    : v1_plans_catalog.defaultForParticulier();
        } catch (IllegalStateException no_plan) {
            return new PlanAbonnementV1(
                    "plan-implicite",
                    subscription.name(),
                    "Plan déduit de l'abonnement (aucun plan correspondant dans le catalogue).",
                    subscription.pricePerMonth(),
                    "EUR",
                    "mensuel",
                    planType(role),
                    new com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LimitesPlanV1(
                            objects, parameters, objects, -1, -1, -1),
                    java.util.List.of(),
                    true,
                    false,
                    subscription.createdAt(),
                    subscription.updatedAt()
            );
        }
        // Aucun plan ne correspond au nom de l'abonnement (plan supprimé, compte historique) : les
        // contrôles de quota appliquent les limites de l'abonnement, donc c'est ce qu'on annonce.
        var base_limits = base.limites();
        return new PlanAbonnementV1(
                base.id(), base.nom(), base.description(), base.prix(), base.devise(),
                base.periodeFacturation(), base.typePlan(),
                new com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LimitesPlanV1(
                        objects, parameters,
                        base_limits != null ? base_limits.maxAppareils() : objects,
                        base_limits != null ? base_limits.retentionDonneeJours() : -1,
                        base_limits != null ? base_limits.maxAlertesParJour() : -1,
                        base_limits != null ? base_limits.limiteTauxApiParMinute() : -1),
                base.fonctionnalites(), base.estActif(), base.estRecommande(),
                base.createdAt(), base.updatedAt()
        );
    }

    private static String planType(UserRole role) {
        return role == UserRole.DEVELOPER ? "plateforme" : "particulier";
    }

    private AbonnementV1 toAbonnement(
            Subscription subscription,
            PlanAbonnementV1 plan,
            UtilisationAbonnementV1 utilisation
    ) {
        String statut = subscription.isActive() ? "actif" : "suspendu";
        Instant debut = subscription.createdAt();
        Instant fin = subscription.expirationDate();
        return new AbonnementV1(
                subscription.id(),
                subscription.userId(),
                plan.id(),
                statut,
                debut,
                fin,
                plan.limites(),
                utilisation,
                plan,
                subscription.createdAt(),
                subscription.updatedAt()
        );
    }

    private UtilisationAbonnementV1 computeUtilisation(UUID user_id, UserRole role, UUID jwt_platform_id) {
        List<UUID> platform_ids = resolvePlatformIds(user_id, role, jwt_platform_id);
        long objets = 0;
        long parametres = 0;
        long appareils = 0;
        for (UUID platform_id : platform_ids) {
            List<PlatformObject> objects = object_persistence_port.findAllByPlatformId(platform_id);
            objets += objects.size();
            for (PlatformObject object : objects) {
                parametres += parameter_persistence_port.countByObjectId(object.id());
                appareils += device_persistence_port.countByObjectId(object.id());
            }
        }
        Instant start_of_day = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        AlertFilter filter = new AlertFilter(
                platform_ids.isEmpty() ? null : platform_ids.get(0),
                user_id, role, null, null, null, null, null, null, start_of_day, null
        );
        long alertes_aujourdhui = manage_alerts_use_case.summary(filter).total();
        long appels_api_aujourdhui = api_usage_counter.countToday(user_id);
        return new UtilisationAbonnementV1(
                objets, parametres, appareils, alertes_aujourdhui, appels_api_aujourdhui
        );
    }

    private List<UUID> resolvePlatformIds(UUID user_id, UserRole role, UUID jwt_platform_id) {
        if (role == UserRole.INDIVIDUAL) {
            return List.of(v1_platform_context_service.ensurePersonalPlatform(user_id).id());
        }
        if (role == UserRole.DEVELOPER) {
            return platform_persistence_port.findAllByDeveloperId(user_id).stream()
                    .map(Platform::id)
                    .toList();
        }
        if (jwt_platform_id != null) {
            return List.of(jwt_platform_id);
        }
        return List.of();
    }

    /**
     * Resolves a plan limit into the value stored on the subscription.
     *
     * <p>The project convention is that 0 means "not specified" (fall back to the historical
     * default) while a negative value means "unlimited" (for example -1) and must be preserved
     * as-is. Using {@code value > 0} here silently turned unlimited test plans into
     * 3 parameters / 5 objects, which produced the PARAMETER_LIMIT_EXCEEDED (limit: 3) errors.</p>
     */
    private static int limitOrDefault(int value, int default_value) {
        return value == 0 ? default_value : value;
    }
}
