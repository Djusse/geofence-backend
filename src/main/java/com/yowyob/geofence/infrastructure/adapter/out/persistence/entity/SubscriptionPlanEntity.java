package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * JPA entity for subscription plans.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
@Entity
@Table(name = "subscription_plans")
public class SubscriptionPlanEntity {

    @Id
    @Column(name = "id", nullable = false, length = 100)
    private String id;

    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "prix", nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    @Column(name = "devise", nullable = false, length = 10)
    private String devise;

    @Column(name = "periode_facturation", nullable = false, length = 20)
    private String periodeFacturation;

    @Column(name = "type_plan", nullable = false, length = 20)
    private String typePlan;

    @Column(name = "max_objets", nullable = false)
    private Integer maxObjets;

    @Column(name = "max_parametres", nullable = false)
    private Integer maxParametres;

    @Column(name = "max_appareils", nullable = false)
    private Integer maxAppareils;

    @Column(name = "retention_jours", nullable = false)
    private Integer retentionJours;

    @Column(name = "max_alertes_par_jour", nullable = false)
    private Integer maxAlertesParJour;

    @Column(name = "limite_requetes_api", nullable = false)
    private Integer limiteRequetesApi;

    @Column(name = "max_utilisateurs")
    private Integer maxUtilisateurs;

    @Column(name = "fonctionnalites", nullable = false, columnDefinition = "TEXT")
    private String fonctionnalites;

    @Column(name = "est_actif", nullable = false)
    private Boolean estActif;

    @Column(name = "est_recommande", nullable = false)
    private Boolean estRecommande;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Getters and Setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public String getDevise() {
        return devise;
    }

    public void setDevise(String devise) {
        this.devise = devise;
    }

    public String getPeriodeFacturation() {
        return periodeFacturation;
    }

    public void setPeriodeFacturation(String periodeFacturation) {
        this.periodeFacturation = periodeFacturation;
    }

    public String getTypePlan() {
        return typePlan;
    }

    public void setTypePlan(String typePlan) {
        this.typePlan = typePlan;
    }

    public Integer getMaxObjets() {
        return maxObjets;
    }

    public void setMaxObjets(Integer maxObjets) {
        this.maxObjets = maxObjets;
    }

    public Integer getMaxParametres() {
        return maxParametres;
    }

    public void setMaxParametres(Integer maxParametres) {
        this.maxParametres = maxParametres;
    }

    public Integer getMaxAppareils() {
        return maxAppareils;
    }

    public void setMaxAppareils(Integer maxAppareils) {
        this.maxAppareils = maxAppareils;
    }

    public Integer getRetentionJours() {
        return retentionJours;
    }

    public void setRetentionJours(Integer retentionJours) {
        this.retentionJours = retentionJours;
    }

    public Integer getMaxAlertesParJour() {
        return maxAlertesParJour;
    }

    public void setMaxAlertesParJour(Integer maxAlertesParJour) {
        this.maxAlertesParJour = maxAlertesParJour;
    }

    public Integer getLimiteRequetesApi() {
        return limiteRequetesApi;
    }

    public void setLimiteRequetesApi(Integer limiteRequetesApi) {
        this.limiteRequetesApi = limiteRequetesApi;
    }

    public Integer getMaxUtilisateurs() {
        return maxUtilisateurs;
    }

    public void setMaxUtilisateurs(Integer maxUtilisateurs) {
        this.maxUtilisateurs = maxUtilisateurs;
    }

    public String getFonctionnalites() {
        return fonctionnalites;
    }

    public void setFonctionnalites(String fonctionnalites) {
        this.fonctionnalites = fonctionnalites;
    }

    public Boolean getEstActif() {
        return estActif;
    }

    public void setEstActif(Boolean estActif) {
        this.estActif = estActif;
    }

    public Boolean getEstRecommande() {
        return estRecommande;
    }

    public void setEstRecommande(Boolean estRecommande) {
        this.estRecommande = estRecommande;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
