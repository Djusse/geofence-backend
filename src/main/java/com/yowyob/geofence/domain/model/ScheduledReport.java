package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * A user-configured scheduled report delivery.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class ScheduledReport {

    private final UUID id;
    private final UUID user_id;
    private final String titre;
    private final String portee;
    private final String frequence;
    private final String format;
    private final String email_destinataire;
    private final boolean est_actif;
    private final Instant prochain_envoi_at;
    private final Instant created_at;

    public ScheduledReport(
            UUID id,
            UUID user_id,
            String titre,
            String portee,
            String frequence,
            String format,
            String email_destinataire,
            boolean est_actif,
            Instant prochain_envoi_at,
            Instant created_at
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Report ID cannot be null");
        }
        if (user_id == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Report title cannot be blank");
        }
        if (portee == null || portee.isBlank()) {
            throw new IllegalArgumentException("Report scope cannot be blank");
        }
        if (frequence == null || frequence.isBlank()) {
            throw new IllegalArgumentException("Report frequency cannot be blank");
        }
        if (format == null || format.isBlank()) {
            throw new IllegalArgumentException("Report format cannot be blank");
        }
        if (email_destinataire == null || email_destinataire.isBlank()) {
            throw new IllegalArgumentException("Recipient email cannot be blank");
        }
        if (prochain_envoi_at == null) {
            throw new IllegalArgumentException("Next send timestamp cannot be null");
        }
        if (created_at == null) {
            throw new IllegalArgumentException("Created timestamp cannot be null");
        }
        this.id = id;
        this.user_id = user_id;
        this.titre = titre.trim();
        this.portee = portee.trim();
        this.frequence = frequence.trim();
        this.format = format.trim();
        this.email_destinataire = email_destinataire.trim();
        this.est_actif = est_actif;
        this.prochain_envoi_at = prochain_envoi_at;
        this.created_at = created_at;
    }

    public static ScheduledReport create(
            UUID user_id,
            String titre,
            String portee,
            String frequence,
            String format,
            String email_destinataire,
            Instant prochain_envoi_at
    ) {
        return new ScheduledReport(
                UUID.randomUUID(),
                user_id,
                titre,
                portee,
                frequence,
                format,
                email_destinataire,
                true,
                prochain_envoi_at,
                Instant.now()
        );
    }

    public ScheduledReport withUpdates(
            String titre,
            String portee,
            String frequence,
            String format,
            String email_destinataire,
            Boolean est_actif
    ) {
        return new ScheduledReport(
                id,
                user_id,
                titre != null ? titre : this.titre,
                portee != null ? portee : this.portee,
                frequence != null ? frequence : this.frequence,
                format != null ? format : this.format,
                email_destinataire != null ? email_destinataire : this.email_destinataire,
                est_actif != null ? est_actif : this.est_actif,
                prochain_envoi_at,
                created_at
        );
    }

    public ScheduledReport withNextSendAt(Instant next_send) {
        return new ScheduledReport(
                id,
                user_id,
                titre,
                portee,
                frequence,
                format,
                email_destinataire,
                est_actif,
                next_send,
                created_at
        );
    }

    public UUID id() { return id; }
    public UUID userId() { return user_id; }
    public String titre() { return titre; }
    public String portee() { return portee; }
    public String frequence() { return frequence; }
    public String format() { return format; }
    public String emailDestinataire() { return email_destinataire; }
    public boolean estActif() { return est_actif; }
    public Instant prochainEnvoiAt() { return prochain_envoi_at; }
    public Instant createdAt() { return created_at; }
}
