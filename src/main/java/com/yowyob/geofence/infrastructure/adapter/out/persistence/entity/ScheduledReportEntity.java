package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for user scheduled reports.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Entity
@Table(name = "scheduled_reports")
public class ScheduledReportEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "titre", nullable = false, length = 255)
    private String titre;

    @Column(name = "portee", nullable = false, length = 64)
    private String portee;

    @Column(name = "frequence", nullable = false, length = 32)
    private String frequence;

    @Column(name = "format", nullable = false, length = 16)
    private String format;

    @Column(name = "email_destinataire", nullable = false, length = 255)
    private String emailDestinataire;

    @Column(name = "est_actif", nullable = false)
    private boolean estActif;

    @Column(name = "prochain_envoi_at", nullable = false)
    private Instant prochainEnvoiAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ScheduledReportEntity() {
    }

    public ScheduledReportEntity(
            UUID id,
            UUID userId,
            String titre,
            String portee,
            String frequence,
            String format,
            String emailDestinataire,
            boolean estActif,
            Instant prochainEnvoiAt,
            Instant createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.titre = titre;
        this.portee = portee;
        this.frequence = frequence;
        this.format = format;
        this.emailDestinataire = emailDestinataire;
        this.estActif = estActif;
        this.prochainEnvoiAt = prochainEnvoiAt;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getPortee() { return portee; }
    public void setPortee(String portee) { this.portee = portee; }
    public String getFrequence() { return frequence; }
    public void setFrequence(String frequence) { this.frequence = frequence; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getEmailDestinataire() { return emailDestinataire; }
    public void setEmailDestinataire(String emailDestinataire) { this.emailDestinataire = emailDestinataire; }
    public boolean isEstActif() { return estActif; }
    public void setEstActif(boolean estActif) { this.estActif = estActif; }
    public Instant getProchainEnvoiAt() { return prochainEnvoiAt; }
    public void setProchainEnvoiAt(Instant prochainEnvoiAt) { this.prochainEnvoiAt = prochainEnvoiAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
