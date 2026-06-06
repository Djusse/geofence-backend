package com.yowyob.geofence.application.service;

import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LimitesPlanV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlanAbonnementV1;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Static subscription plan catalogue aligned with the frontend {@code PLANS_MOCK}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class V1PlansCatalog {

    private static final Instant SEED_DATE = Instant.parse("2024-01-01T00:00:00Z");
    private final List<PlanAbonnementV1> plans = new ArrayList<>(List.of(
            planParticulier("plan-particulier-gratuit", "Gratuit",
                    "Commencez gratuitement avec 2 objets et 2 paramètres par objet.",
                    BigDecimal.ZERO, limites(2, 2, 2, 30, 20, 30),
                    List.of("2 objets surveillés", "2 paramètres par objet", "Notifications par email", "Historique 30 jours"),
                    false),
            planParticulier("plan-particulier-standard", "Standard",
                    "Idéal pour un usage personnel avancé avec 10 objets.",
                    new BigDecimal("9.99"), limites(10, 5, 10, 90, 200, 120),
                    List.of("10 objets surveillés", "5 paramètres par objet", "Export CSV/JSON", "Support par email"),
                    true),
            planParticulier("plan-particulier-premium", "Premium",
                    "Objets et paramètres illimités pour une surveillance totale.",
                    new BigDecimal("29.99"), limites(-1, -1, -1, -1, -1, 600),
                    List.of("Objets illimités", "Historique illimité", "Support prioritaire"),
                    false),
            planPlateforme("plan-plateforme-gratuit", "Gratuit",
                    "Démarrez gratuitement avec 5 utilisateurs et 3 objets par utilisateur.",
                    BigDecimal.ZERO, limites(3, 2, 3, 30, 50, 60),
                    List.of("1 plateforme", "3 objets par plateforme", "Webhooks"),
                    false),
            planPlateforme("plan-plateforme-business", "Business",
                    "Pour les équipes en croissance avec 50 utilisateurs.",
                    new BigDecimal("49.99"), limites(20, 10, 20, 365, 1000, 300),
                    List.of("3 plateformes", "20 objets par plateforme", "Clés API plateforme"),
                    true),
            planPlateforme("plan-plateforme-enterprise", "Enterprise",
                    "Capacités illimitées et support dédié.",
                    new BigDecimal("199.99"), limites(-1, -1, -1, -1, -1, 2000),
                    List.of("Plateformes illimitées", "SLA garanti", "Support prioritaire dédié"),
                    false)
    ));

    public List<PlanAbonnementV1> listAll() {
        return List.copyOf(plans);
    }

    public List<PlanAbonnementV1> listByType(String type_plan) {
        if (type_plan == null || type_plan.isBlank()) {
            return listAll();
        }
        String normalized = type_plan.trim().toLowerCase(Locale.ROOT);
        return plans.stream()
                .filter(plan -> plan.typePlan().equalsIgnoreCase(normalized))
                .toList();
    }

    public Optional<PlanAbonnementV1> findById(String plan_id) {
        return plans.stream().filter(plan -> plan.id().equals(plan_id)).findFirst();
    }

    public Optional<PlanAbonnementV1> findByNom(String nom) {
        if (nom == null || nom.isBlank()) {
            return Optional.empty();
        }
        return plans.stream()
                .filter(plan -> plan.nom().equalsIgnoreCase(nom.trim()))
                .findFirst();
    }

    public PlanAbonnementV1 create(PlanAbonnementV1 plan) {
        if (findById(plan.id()).isPresent()) {
            throw new IllegalArgumentException("Plan déjà existant: " + plan.id());
        }
        plans.add(plan);
        return plan;
    }

    public PlanAbonnementV1 update(String plan_id, PlanAbonnementV1 updated) {
        for (int i = 0; i < plans.size(); i++) {
            if (plans.get(i).id().equals(plan_id)) {
                plans.set(i, updated);
                return updated;
            }
        }
        throw new IllegalArgumentException("Plan introuvable: " + plan_id);
    }

    public void delete(String plan_id) {
        if (!plans.removeIf(plan -> plan.id().equals(plan_id))) {
            throw new IllegalArgumentException("Plan introuvable: " + plan_id);
        }
    }

    public PlanAbonnementV1 defaultForParticulier() {
        return findById("plan-particulier-gratuit").orElseThrow();
    }

    public PlanAbonnementV1 defaultForPlateforme() {
        return findById("plan-plateforme-gratuit").orElseThrow();
    }

    private static PlanAbonnementV1 planParticulier(
            String id, String nom, String description, BigDecimal prix,
            LimitesPlanV1 limites, List<String> fonctionnalites, boolean est_recommande
    ) {
        return new PlanAbonnementV1(
                id, nom, description, prix, "EUR", "mensuel", "particulier",
                limites, fonctionnalites, true, est_recommande, SEED_DATE, SEED_DATE
        );
    }

    private static PlanAbonnementV1 planPlateforme(
            String id, String nom, String description, BigDecimal prix,
            LimitesPlanV1 limites, List<String> fonctionnalites, boolean est_recommande
    ) {
        return new PlanAbonnementV1(
                id, nom, description, prix, "EUR", "mensuel", "plateforme",
                limites, fonctionnalites, true, est_recommande, SEED_DATE, SEED_DATE
        );
    }

    private static LimitesPlanV1 limites(
            int max_objets,
            int max_parametres,
            int max_appareils,
            int retention,
            int max_alertes,
            int limite_api
    ) {
        return new LimitesPlanV1(max_objets, max_parametres, max_appareils, retention, max_alertes, limite_api);
    }
}
