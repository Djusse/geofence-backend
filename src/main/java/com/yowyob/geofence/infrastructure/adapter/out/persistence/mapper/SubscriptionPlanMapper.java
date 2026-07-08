package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LimitesPlanV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlanAbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SubscriptionPlanEntity;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Maps subscription plan entities to DTOs and vice versa.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
@Component
public class SubscriptionPlanMapper {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};

    public PlanAbonnementV1 toDto(SubscriptionPlanEntity entity) {
        if (entity == null) {
            return null;
        }
        return new PlanAbonnementV1(
                entity.getId(),
                entity.getNom(),
                entity.getDescription(),
                entity.getPrix(),
                entity.getDevise(),
                entity.getPeriodeFacturation(),
                entity.getTypePlan(),
                new LimitesPlanV1(
                        entity.getMaxObjets(),
                        entity.getMaxParametres(),
                        entity.getMaxAppareils(),
                        entity.getRetentionJours(),
                        entity.getMaxAlertesParJour(),
                        entity.getLimiteRequetesApi()
                ),
                parseFonctionnalites(entity.getFonctionnalites()),
                entity.getEstActif(),
                entity.getEstRecommande(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public SubscriptionPlanEntity toEntity(PlanAbonnementV1 dto) {
        if (dto == null) {
            return null;
        }
        SubscriptionPlanEntity entity = new SubscriptionPlanEntity();
        entity.setId(dto.id());
        entity.setNom(dto.nom() != null ? dto.nom() : "");
        entity.setDescription(dto.description() != null ? dto.description() : "");
        entity.setPrix(dto.prix() != null ? dto.prix() : java.math.BigDecimal.ZERO);
        entity.setDevise(dto.devise() != null ? dto.devise() : "EUR");
        entity.setPeriodeFacturation(dto.periodeFacturation() != null ? dto.periodeFacturation() : "MENSUEL");
        entity.setTypePlan(dto.typePlan() != null ? dto.typePlan() : "particulier");
        if (dto.limites() != null) {
            entity.setMaxObjets(dto.limites().maxObjets());
            entity.setMaxParametres(dto.limites().maxParametresParObjet());
            entity.setMaxAppareils(dto.limites().maxAppareils());
            entity.setRetentionJours(dto.limites().retentionDonneeJours());
            entity.setMaxAlertesParJour(dto.limites().maxAlertesParJour());
            entity.setLimiteRequetesApi(dto.limites().limiteTauxApiParMinute());
        } else {
            // Valeurs par défaut sécurisées si limites absent
            entity.setMaxObjets(-1);
            entity.setMaxParametres(-1);
            entity.setMaxAppareils(-1);
            entity.setRetentionJours(-1);
            entity.setMaxAlertesParJour(-1);
            entity.setLimiteRequetesApi(-1);
        }
        entity.setFonctionnalites(serializeFonctionnalites(dto.fonctionnalites()));
        entity.setEstActif(dto.estActif());
        entity.setEstRecommande(dto.estRecommande() != null ? dto.estRecommande() : false);
        entity.setCreatedAt(dto.createdAt() != null ? dto.createdAt() : Instant.now());
        entity.setUpdatedAt(dto.updatedAt() != null ? dto.updatedAt() : Instant.now());
        return entity;
    }

    private List<String> parseFonctionnalites(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(json, STRING_LIST_TYPE);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to parse fonctionnalites JSON: " + json, e);
        }
    }

    private String serializeFonctionnalites(List<String> fonctionnalites) {
        if (fonctionnalites == null || fonctionnalites.isEmpty()) {
            return "[]";
        }
        try {
            return MAPPER.writeValueAsString(fonctionnalites);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize fonctionnalites", e);
        }
    }
}
