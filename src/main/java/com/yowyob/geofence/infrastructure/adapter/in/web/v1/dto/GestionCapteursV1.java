package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Payloads of the sensor manager. */
public final class GestionCapteursV1 {

    private GestionCapteursV1() {
    }

    /** {@code secret} is only ever received; {@code secretDefini} is only ever sent. */
    public record Authentification(
            String type, String nom, String secret, Boolean secretDefini, String cheminConnexion,
            String champIdentifiant, String champSecret, String cheminJeton, String enTeteJeton
    ) {
    }

    public record Reglages(
            String adresseListe, String cheminListe, String cheminIdentifiant, String cheminNom,
            String adresseMesures, String cheminReleves, String cheminCapteurReleve, String cheminDate, String fuseau
    ) {
    }

    public record Connecteur(
            UUID id, String nom, String mode, String urlBase, Reglages reglages, Authentification authentification,
            Integer intervalleSecondes, Boolean actif, String cheminReception,
            Instant derniereLecture, String derniereErreur, Instant createdAt
    ) {
    }

    public record Mesure(
            String cle, String nom, String type, String unite, String chemin, String cheminLongitude,
            BigDecimal facteur, BigDecimal decalage
    ) {
    }

    public record Modele(
            UUID id, UUID connecteurId, String nom, String fabricant, List<Mesure> mesures, String cheminBatterie,
            Long nombreCapteurs
    ) {
    }

    /** {@code cible}: {@code liste} (sensors of the account) or {@code mesures}. */
    public record DemandeEssai(
            UUID connecteurId, Connecteur connecteur, String cible, String identifiant, String exemple,
            List<Mesure> mesures, String cheminBatterie
    ) {
    }

    public record AppareilDistant(String identifiant, String nom, boolean dejaImporte) {
    }

    public record Champ(String chemin, Object valeur) {
    }

    public record ResultatEssai(
            boolean ok, String erreur, Long dureeMs, String reponse, List<Champ> champs, List<String> listes,
            List<AppareilDistant> capteurs, Map<String, Object> mesures, Instant dateMesure, Integer batterie,
            Integer nombreReleves
    ) {
    }

    public record CapteurAImporter(String identifiant, String nom) {
    }

    public record DemandeImport(UUID modeleId, List<CapteurAImporter> capteurs) {
    }

    public record ResultatImport(int ajoutes, List<String> ignores) {
    }

    public record Capteur(
            UUID id, UUID modeleId, String modele, String connecteur, String identifiant, String nom,
            String codeActivation, String statut, boolean actif, String objet, String plateforme,
            Instant activeLe, Instant dernierContact, Integer batterie, String erreur
    ) {
    }

    public record ModificationCapteur(String nom, Boolean actif) {
    }

    public record DemandeActivation(String codeActivation) {
    }

    /** {@code mesuresNonCreees}: measures left out because of the plan limit. */
    public record ResultatActivation(
            AppareilV1 appareil, String modele, List<String> parametresCrees, List<String> mesuresNonCreees
    ) {
    }

    /**
     * What the owner of an object sees of its sensor; every field but the first may be null.
     *
     * @param mesuresNonEnregistrees measures without parameter, because the plan allows no more
     */
    public record EtatCapteur(
            boolean associe, String modele, String fabricant, String codeActivation, String statut,
            Instant dernierContact, Integer batterie, Integer frequenceSecondes, List<String> mesures,
            List<String> mesuresNonEnregistrees
    ) {
    }
}
