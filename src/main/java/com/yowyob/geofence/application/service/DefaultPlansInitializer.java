package com.yowyob.geofence.application.service;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SubscriptionPlanEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.repository.SubscriptionPlanJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Garantit au démarrage que le catalogue contient les plans par défaut.
 *
 * <p>Les plans canoniques sont semés par les migrations Flyway (V13, corrigée par V24), mais
 * Flyway ne rejoue jamais une migration déjà appliquée : sur une base dont les données ont été
 * vidées, le catalogue restait sans plan et l'inscription comme {@code GET /v1/abonnement}
 * échouaient. Ce chargeur recrée les plans canoniques d'un type <em>uniquement lorsque ce type n'a
 * plus aucun plan</em> : un plan supprimé volontairement par le superAdmin alors que d'autres
 * plans existent n'est donc jamais ressuscité, et un plan modifié n'est jamais écrasé.</p>
 */
@Component
public class DefaultPlansInitializer implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultPlansInitializer.class);

    private final SubscriptionPlanJpaRepository repository;

    public DefaultPlansInitializer(SubscriptionPlanJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedTypeIfEmpty("particulier",
                plan("plan-particulier-gratuit", "Gratuit",
                        "Commencez gratuitement avec 2 objets et 2 paramètres par objet.",
                        "0.00", "particulier", 2, 2, 2, 30, 20, 30,
                        "[\"2 objets surveillés\", \"2 paramètres par objet\", \"Notifications par email\", \"Historique 30 jours\"]", false),
                plan("plan-particulier-standard", "Standard",
                        "Idéal pour un usage personnel avancé avec 10 objets.",
                        "9.99", "particulier", 10, 5, 10, 90, 200, 120,
                        "[\"10 objets surveillés\", \"5 paramètres par objet\", \"Export CSV/JSON\", \"Support par email\"]", true),
                plan("plan-particulier-premium", "Premium",
                        "Objets et paramètres illimités pour une surveillance totale.",
                        "29.99", "particulier", -1, -1, -1, -1, -1, 600,
                        "[\"Objets illimités\", \"Historique illimité\", \"Support prioritaire\"]", false));
        seedTypeIfEmpty("plateforme",
                plan("plan-plateforme-gratuit", "Gratuit",
                        "Démarrez gratuitement avec 3 objets et 2 paramètres par objet.",
                        "0.00", "plateforme", 3, 2, 3, 30, 50, 60,
                        "[\"1 plateforme\", \"3 objets par plateforme\", \"Webhooks\"]", false),
                plan("plan-plateforme-business", "Business",
                        "Pour les équipes en croissance avec 20 objets.",
                        "49.99", "plateforme", 20, 10, 20, 365, 1000, 300,
                        "[\"20 objets par plateforme\", \"Clés API plateforme\", \"Webhooks\"]", true),
                plan("plan-plateforme-enterprise", "Enterprise",
                        "Capacités illimitées et support dédié.",
                        "199.99", "plateforme", -1, -1, -1, -1, -1, 2000,
                        "[\"Objets illimités\", \"Support dédié\", \"Webhooks\"]", false));
    }

    private void seedTypeIfEmpty(String type_plan, SubscriptionPlanEntity... defaults) {
        if (repository.countByTypePlanIgnoreCase(type_plan) > 0) {
            return;
        }
        LOG.warn("Aucun plan '{}' en base : création des {} plans par défaut.", type_plan, defaults.length);
        for (SubscriptionPlanEntity entity : defaults) {
            repository.save(entity);
        }
    }

    private static SubscriptionPlanEntity plan(
            String id, String nom, String description, String prix, String type_plan,
            int max_objets, int max_parametres, int max_appareils, int retention_jours,
            int max_alertes_par_jour, int limite_requetes_api, String fonctionnalites_json,
            boolean recommande
    ) {
        SubscriptionPlanEntity entity = new SubscriptionPlanEntity();
        entity.setId(id);
        entity.setNom(nom);
        entity.setDescription(description);
        entity.setPrix(new BigDecimal(prix));
        entity.setDevise("EUR");
        entity.setPeriodeFacturation("mensuel");
        entity.setTypePlan(type_plan);
        entity.setMaxObjets(max_objets);
        entity.setMaxParametres(max_parametres);
        entity.setMaxAppareils(max_appareils);
        entity.setRetentionJours(retention_jours);
        entity.setMaxAlertesParJour(max_alertes_par_jour);
        entity.setLimiteRequetesApi(limite_requetes_api);
        entity.setFonctionnalites(fonctionnalites_json);
        entity.setEstActif(true);
        entity.setEstRecommande(recommande);
        Instant now = Instant.now();
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        return entity;
    }
}
