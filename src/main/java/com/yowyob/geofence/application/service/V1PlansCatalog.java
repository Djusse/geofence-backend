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
        return repository.findByNomIgnoreCase(nom.trim()).map(mapper::toDto);
    }

    public PlanAbonnementV1 create(PlanAbonnementV1 plan) {
        if (repository.existsById(plan.id())) {
            throw new IllegalArgumentException("Plan déjà existant: " + plan.id());
        }
        var entity = mapper.toEntity(plan);
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return mapper.toDto(repository.save(entity));
    }

    public PlanAbonnementV1 update(String plan_id, PlanAbonnementV1 updated) {
        var existing = repository.findById(plan_id)
                .orElseThrow(() -> new IllegalArgumentException("Plan introuvable: " + plan_id));
        
        var entity = mapper.toEntity(updated);
        entity.setId(plan_id);
        entity.setCreatedAt(existing.getCreatedAt()); // Preserve createdAt
        entity.setUpdatedAt(Instant.now());
        return mapper.toDto(repository.save(entity));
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
