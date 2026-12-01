package com.yowyob.geofence.application.service;

import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlanAbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.SubscriptionPlanMapper;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.repository.SubscriptionPlanJpaRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Subscription plan catalog backed by database persistence.
 * Plans are now dynamically managed by super-admin via {@code /v1/admin/plans}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 * @updated 2026-06-09 - Migrated from in-memory to database storage
 */
@Component
public class V1PlansCatalog {

    private final SubscriptionPlanJpaRepository repository;
    private final SubscriptionPlanMapper mapper;

    public V1PlansCatalog(
            SubscriptionPlanJpaRepository repository,
            SubscriptionPlanMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<PlanAbonnementV1> listAll() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    /**
     * Lists only active plans, optionally filtered by type.
     * Used for public-facing endpoints — inactive plans must never be shown to users.
     */
    public List<PlanAbonnementV1> listActive(String type_plan) {
        List<PlanAbonnementV1> active = repository.findByEstActifTrue().stream()
                .map(mapper::toDto)
                .toList();
        if (type_plan == null || type_plan.isBlank()) {
            return active;
        }
        String normalized = type_plan.trim().toLowerCase(Locale.ROOT);
        return active.stream()
                .filter(p -> p.typePlan() != null && p.typePlan().equalsIgnoreCase(normalized))
                .toList();
    }

    public List<PlanAbonnementV1> listByType(String type_plan) {
        if (type_plan == null || type_plan.isBlank()) {
            return listAll();
        }
        String normalized = type_plan.trim().toLowerCase(Locale.ROOT);
        return repository.findByTypePlanIgnoreCase(normalized).stream()
                .map(mapper::toDto)
                .toList();
    }

    public Optional<PlanAbonnementV1> findById(String plan_id) {
        return repository.findById(plan_id).map(mapper::toDto);
    }

    public Optional<PlanAbonnementV1> findByNom(String nom) {
        if (nom == null || nom.isBlank()) {
            return Optional.empty();
        }
        return repository.findByNomIgnoreCaseAndEstActifTrue(nom.trim()).map(mapper::toDto);
    }

    public PlanAbonnementV1 create(PlanAbonnementV1 plan) {
        // Génère un id slug si le frontend n'en fournit pas
        String id = (plan.id() != null && !plan.id().isBlank())
                ? plan.id().trim()
                : generateId(plan.nom(), plan.typePlan());

        if (repository.existsById(id)) {
            throw new IllegalArgumentException("Plan déjà existant: " + id);
        }

        // Reconstruire le DTO avec l'id résolu (le record est immutable)
        PlanAbonnementV1 planWithId = new PlanAbonnementV1(
                id,
                plan.nom(),
                plan.description(),
                plan.prix(),
                plan.devise(),
                plan.periodeFacturation(),
                plan.typePlan(),
                plan.limites(),
                plan.fonctionnalites(),
                plan.estActif(),
                plan.estRecommande(),
                plan.createdAt(),
                plan.updatedAt()
        );

        var entity = mapper.toEntity(planWithId);
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return mapper.toDto(repository.save(entity));
    }

    /**
     * Generates a URL-safe slug id from plan name and type.
     * e.g. "Plan Premium" + "particulier" → "plan-particulier-premium-1749123456789"
     */
    private static String generateId(String nom, String typePlan) {
        String type = typePlan != null ? typePlan.toLowerCase(Locale.ROOT) : "plan";
        String slug = nom != null
                ? nom.trim().toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-|-$", "")
                : "custom";
        return "plan-" + type + "-" + slug + "-" + System.currentTimeMillis();
    }

    public PlanAbonnementV1 update(String plan_id, PlanAbonnementV1 updated) {
        var existing = repository.findById(plan_id)
                .orElseThrow(() -> new IllegalArgumentException("Plan introuvable: " + plan_id));

        // Patch partiel : on ne remplace que les champs fournis dans le body.
        // Si un champ est null dans le DTO (ex: envoi partiel { estActif: false }),
        // on conserve la valeur déjà présente en base.
        if (updated.nom() != null)               existing.setNom(updated.nom());
        if (updated.description() != null)       existing.setDescription(updated.description());
        if (updated.prix() != null)              existing.setPrix(updated.prix());
        if (updated.devise() != null)            existing.setDevise(updated.devise());
        if (updated.periodeFacturation() != null) existing.setPeriodeFacturation(updated.periodeFacturation());
        if (updated.typePlan() != null)          existing.setTypePlan(updated.typePlan());
        if (updated.fonctionnalites() != null)   existing.setFonctionnalites(serializeFonctionnalites(updated.fonctionnalites()));
        // estActif est un boolean primitif dans le record — on le met toujours à jour
        // car le frontend peut envoyer { estActif: false } seul pour désactiver un plan.
        existing.setEstActif(updated.estActif());
        // estRecommande est un Boolean nullable — on met à jour si la valeur est explicitement fournie (true ou false)
        existing.setEstRecommande(updated.estRecommande() != null ? updated.estRecommande() : existing.getEstRecommande());
        if (updated.limites() != null) {
            existing.setMaxObjets(updated.limites().maxObjets());
            existing.setMaxParametres(updated.limites().maxParametresParObjet());
            existing.setMaxAppareils(updated.limites().maxAppareils());
            existing.setRetentionJours(updated.limites().retentionDonneeJours());
            existing.setMaxAlertesParJour(updated.limites().maxAlertesParJour());
            existing.setLimiteRequetesApi(updated.limites().limiteTauxApiParMinute());
        }
        existing.setUpdatedAt(Instant.now());

        return mapper.toDto(repository.save(existing));
    }

    private String serializeFonctionnalites(java.util.List<String> fonctionnalites) {
        if (fonctionnalites == null || fonctionnalites.isEmpty()) return "[]";
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(fonctionnalites);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize fonctionnalites", e);
        }
    }

    public void delete(String plan_id) {
        if (!repository.existsById(plan_id)) {
            throw new IllegalArgumentException("Plan introuvable: " + plan_id);
        }
        repository.deleteById(plan_id);
    }

    public PlanAbonnementV1 defaultForParticulier() {
        return findById("plan-particulier-gratuit")
                .orElseThrow(() -> new IllegalStateException("Plan par défaut 'particulier' introuvable"));
    }

    public PlanAbonnementV1 defaultForPlateforme() {
        return findById("plan-plateforme-gratuit")
                .orElseThrow(() -> new IllegalStateException("Plan par défaut 'plateforme' introuvable"));
    }
}
