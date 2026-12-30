package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlanAbonnementV1;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Résout les limites effectives d'un abonnement.
 *
 * <p>Le plan du catalogue (géré par le superAdmin) fait foi : créer ou modifier un plan s'applique
 * immédiatement à ses abonnés, sans attendre qu'ils se réabonnent. La copie des limites portée par
 * l'abonnement ne sert que de repli quand aucun plan ne correspond.</p>
 *
 * <p>Le plan est cherché selon le rôle du compte, comme dans {@code GET /v1/abonnement}. Si le rôle
 * a été changé en base, l'abonnement garde son ancien type : chercher selon ce type ne trouve pas
 * le plan, et la copie des limites s'applique à la place de celles annoncées.</p>
 *
 * <p>Convention : {@code -1} = illimité, {@code 0} = non renseigné (repli sur l'abonnement).</p>
 */
@Component
public class PlanLimitsResolver {

    private final V1PlansCatalog plans_catalog;
    private final UserPersistencePort users;

    public PlanLimitsResolver(V1PlansCatalog plans_catalog, UserPersistencePort users) {
        this.plans_catalog = plans_catalog;
        this.users = users;
    }

    private String planType(Subscription subscription) {
        boolean platform = users.findById(subscription.userId())
                .map(UserAccount::role)
                .map(role -> role == UserRole.DEVELOPER)
                .orElse(subscription instanceof DeveloperSubscription);
        return platform ? "plateforme" : "particulier";
    }

    public Optional<PlanAbonnementV1> planOf(Subscription subscription) {
        if (subscription == null) {
            return Optional.empty();
        }
        return plans_catalog.findForSubscription(subscription.name(), planType(subscription));
    }

    public int maxObjects(Subscription subscription) {
        int own = ownMaxObjects(subscription);
        return planOf(subscription)
                .map(plan -> plan.limites() != null ? plan.limites().maxObjets() : 0)
                .filter(value -> value != 0)
                .orElse(own);
    }

    public int maxParameters(Subscription subscription) {
        int own = ownMaxParameters(subscription);
        return planOf(subscription)
                .map(plan -> plan.limites() != null ? plan.limites().maxParametresParObjet() : 0)
                .filter(value -> value != 0)
                .orElse(own);
    }

    private static int ownMaxObjects(Subscription subscription) {
        if (subscription instanceof DeveloperSubscription developer) {
            return developer.maxObjectsPerPlatform() != null ? developer.maxObjectsPerPlatform() : -1;
        }
        if (subscription instanceof IndividualSubscription individual) {
            return individual.maxObjects() != null ? individual.maxObjects() : -1;
        }
        return 1;
    }

    private static int ownMaxParameters(Subscription subscription) {
        if (subscription instanceof DeveloperSubscription developer) {
            return developer.maxParametersPerObject() != null ? developer.maxParametersPerObject() : -1;
        }
        if (subscription instanceof IndividualSubscription individual) {
            return individual.maxParametersPerObject() != null ? individual.maxParametersPerObject() : -1;
        }
        return -1;
    }
}
