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
    private final com.yowyob.geofence.infrastructure.adapter.out.persistence.repository.SubscriptionJpaRepository subscription_repository;

    public V1PlansCatalog(
            SubscriptionPlanJpaRepository repository,
            SubscriptionPlanMapper mapper,
            com.yowyob.geofence.infrastructure.adapter.out.persistence.repository.SubscriptionJpaRepository subscription_repository
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.subscription_repository = subscription_repository;
    }

    /**
     * Ordre d'affichage stable : par type, puis prix croissant, puis nom. Sans tri, PostgreSQL
     * renvoie les lignes dans l'ordre physique et un plan modifié sautait en fin de liste.
     */
    private static final java.util.Comparator<PlanAbonnementV1> DISPLAY_ORDER = java.util.Comparator
            .comparing((PlanAbonnementV1 p) -> p.typePlan() != null ? p.typePlan().toLowerCase(Locale.ROOT) : "")
            .thenComparing(p -> p.prix() != null ? p.prix() : java.math.BigDecimal.ZERO)
            .thenComparing(p -> p.nom() != null ? p.nom().toLowerCase(Locale.ROOT) : "");

    public List<PlanAbonnementV1> listAll() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .sorted(DISPLAY_ORDER)
                .toList();
    }

    /**
     * Lists only active plans, optionally filtered by type.
     * Used for public-facing endpoints — inactive plans must never be shown to users.
     */
    public List<PlanAbonnementV1> listActive(String type_plan) {
        List<PlanAbonnementV1> active = repository.findByEstActifTrue().stream()
                .map(mapper::toDto)
                .sorted(DISPLAY_ORDER)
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
                .sorted(DISPLAY_ORDER)
                .toList();
    }

    public Optional<PlanAbonnementV1> findById(String plan_id) {
        return repository.findById(plan_id).map(mapper::toDto);
    }

    public Optional<PlanAbonnementV1> findByNom(String nom) {
        if (nom == null || nom.isBlank()) {
            return Optional.empty();
        }
        return repository.findFirstByNomIgnoreCaseAndEstActifTrueOrderByCreatedAtAsc(nom.trim()).map(mapper::toDto);
    }

    /**
     * Recherche par nom ET par type de plan (« plateforme » / « particulier ») : le nom seul est
     * ambigu, les deux familles ayant chacune un plan « Gratuit ».
     */
    public Optional<PlanAbonnementV1> findByNom(String nom, String type_plan) {
        if (nom == null || nom.isBlank()) {
            return Optional.empty();
        }
        if (type_plan == null || type_plan.isBlank()) {
            return findByNom(nom);
        }
        return repository.findFirstByNomIgnoreCaseAndTypePlanIgnoreCaseAndEstActifTrueOrderByCreatedAtAsc(
                nom.trim(), type_plan.trim()).map(mapper::toDto);
    }

    /**
     * Plan auquel un abonnement existant est relié (par nom + type). Un plan actif est préféré,
     * mais un plan désactivé par le superAdmin reste valable pour ses abonnés actuels : seule la
     * souscription de nouveaux clients est fermée.
     */
    public Optional<PlanAbonnementV1> findForSubscription(String nom, String type_plan) {
        if (nom == null || nom.isBlank() || type_plan == null || type_plan.isBlank()) {
            return Optional.empty();
        }
        Optional<PlanAbonnementV1> active = findByNom(nom, type_plan);
        if (active.isPresent()) {
            return active;
        }
        return repository.findFirstByNomIgnoreCaseAndTypePlanIgnoreCaseOrderByCreatedAtAsc(
                nom.trim(), type_plan.trim()).map(mapper::toDto);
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

    @org.springframework.transaction.annotation.Transactional
    public PlanAbonnementV1 update(String plan_id, PlanAbonnementV1 updated) {
        var existing = repository.findById(plan_id)
                .orElseThrow(() -> new IllegalArgumentException("Plan introuvable: " + plan_id));
        String previous_name = existing.getNom();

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

        PlanAbonnementV1 saved = mapper.toDto(repository.save(existing));
        // Les abonnements sont reliés au plan par son nom : un renommage doit les suivre, sinon
        // les abonnés retomberaient silencieusement sur les limites du plan gratuit.
        if (previous_name != null && saved.nom() != null && !previous_name.equalsIgnoreCase(saved.nom())) {
            if ("plateforme".equalsIgnoreCase(saved.typePlan())) {
                subscription_repository.renameDeveloperSubscriptions(previous_name, saved.nom());
            } else {
                subscription_repository.renameIndividualSubscriptions(previous_name, saved.nom());
            }
        }
        return saved;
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
        // 1. Cherche d'abord l'ID canonique
        Optional<PlanAbonnementV1> canonical = findById("plan-particulier-gratuit");
        if (canonical.isPresent()) return canonical.get();
        // 2. Fallback : premier plan actif de type particulier (prix le plus bas)
        return repository.findByEstActifTrue().stream()
                .filter(e -> "particulier".equalsIgnoreCase(e.getTypePlan()))
                .min(java.util.Comparator.comparingDouble(
                        e -> e.getPrix() != null ? e.getPrix().doubleValue() : 0))
                .map(mapper::toDto)
                .orElseThrow(() -> new IllegalStateException(
                        "Aucun plan particulier actif en base. Créez au moins un plan via /v1/admin/plans."));
    }

    public PlanAbonnementV1 defaultForPlateforme() {
        // 1. Cherche d'abord l'ID canonique
        Optional<PlanAbonnementV1> canonical = findById("plan-plateforme-gratuit");
        if (canonical.isPresent()) return canonical.get();
        // 2. Fallback : premier plan actif de type plateforme (prix le plus bas)
        return repository.findByEstActifTrue().stream()
                .filter(e -> "plateforme".equalsIgnoreCase(e.getTypePlan()))
                .min(java.util.Comparator.comparingDouble(
                        e -> e.getPrix() != null ? e.getPrix().doubleValue() : 0))
                .map(mapper::toDto)
                .orElseThrow(() -> new IllegalStateException(
                        "Aucun plan plateforme actif en base. Créez au moins un plan via /v1/admin/plans."));
    }
}
