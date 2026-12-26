package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ScheduledReport;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.domain.port.out.ScheduledReportPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RapportGenereV1;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class V1ScheduledReportMonitorScheduler {

    private static final Logger log = LoggerFactory.getLogger(V1ScheduledReportMonitorScheduler.class);

    private final ScheduledReportPersistencePort persistence_port;
    private final UserPersistencePort user_persistence_port;
    private final V1RapportService rapport_service;
    private final EmailSenderPort email_sender_port;
    private final String frontend_url;

    public V1ScheduledReportMonitorScheduler(
            ScheduledReportPersistencePort persistence_port,
            UserPersistencePort user_persistence_port,
            V1RapportService rapport_service,
            EmailSenderPort email_sender_port,
            @Value("${geofence.frontend-url:http://localhost:3000}") String frontend_url
    ) {
        this.persistence_port = persistence_port;
        this.user_persistence_port = user_persistence_port;
        this.rapport_service = rapport_service;
        this.email_sender_port = email_sender_port;
        this.frontend_url = frontend_url == null || frontend_url.isBlank()
                ? "http://localhost:3000"
                : frontend_url.replaceAll("/+$", "");
    }

    @Scheduled(fixedDelayString = "${geofence.scheduled-reports.poll-interval-ms:300000}")
    public void processDueReports() {
        Instant now = Instant.now();
        List<ScheduledReport> dueReports = persistence_port.findAllActiveDueBefore(now);
        
        for (ScheduledReport report : dueReports) {
            try {
                UserAccount user = user_persistence_port.findById(report.userId()).orElse(null);
                if (user == null) {
                    log.warn("User {} not found for report {}", report.userId(), report.id());
                    continue;
                }

                Map<String, Object> body = new HashMap<>();
                body.put("portee", report.portee());
                body.put("titre", report.titre());
                body.put("inclureStatistiques", true);
                body.put("inclureSeries", true);
                body.put("inclureAlertes", true);
                
                body.put("plageDate", buildPlageDate(report.frequence(), now));

                RapportGenereV1 genere = rapport_service.generer(user.id(), user.role(), null, body);

                String subject = "Rapport planifié : " + report.titre();
                
                String textFallback = "Bonjour,\n\n" +
                        "Voici votre rapport planifié généré le " + genere.genereLe() + ".\n" +
                        "Portée : " + genere.portee() + "\n" +
                        "Période : du " + genere.plageDate().debut() + " au " + genere.plageDate().fin() + "\n\n" +
                        "Résumé :\n" +
                        " - Objets concernés : " + genere.statistiques().objetsConcernes() + "\n" +
                        " - Total mesures : " + genere.statistiques().nombreMesures() + "\n" +
                        " - Total alertes : " + genere.statistiques().nombreAlertes() + "\n\n" +
                        "Cordialement,\nL'équipe Yowfencer";

                String htmlContent = """
                    <div style="background-color: #f8fafc; border: 1px solid #e2e8f0; border-radius: 12px; padding: 24px; margin: 24px 0;">
                        <h3 style="margin-top: 0; color: #061939; font-size: 16px; border-bottom: 2px solid #e2e8f0; padding-bottom: 8px; font-weight: bold;">Résumé de la période</h3>
                        <table style="width: 100%%; border-collapse: collapse; font-size: 14px;">
                            <tr><td style="padding: 10px 0; font-weight: bold; color: #061939; border-bottom: 1px solid #e2e8f0; width: 50%%;">Objets concernés</td><td style="padding: 10px 0; color: #475569; border-bottom: 1px solid #e2e8f0;">%d</td></tr>
                            <tr><td style="padding: 10px 0; font-weight: bold; color: #061939; border-bottom: 1px solid #e2e8f0;">Total mesures</td><td style="padding: 10px 0; color: #475569; border-bottom: 1px solid #e2e8f0;">%d</td></tr>
                            <tr><td style="padding: 10px 0; font-weight: bold; color: #061939;">Total alertes</td><td style="padding: 10px 0; color: #ef4444; font-weight: bold;">%d</td></tr>
                        </table>
                    </div>
                    """.formatted(
                            genere.statistiques().objetsConcernes(),
                            genere.statistiques().nombreMesures(),
                            genere.statistiques().nombreAlertes()
                    );

                String htmlBody = EmailTemplateHelper.buildHtmlEmail(
                        subject,
                        "Votre rapport est prêt",
                        "Voici le résumé de votre rapport planifié généré le " + genere.genereLe() + " (Portée : " + genere.portee() + ").",
                        htmlContent,
                        "Consulter les rapports",
                        frontend_url + "/statistiques"
                );

                email_sender_port.sendHtml(report.emailDestinataire(), subject, htmlBody, textFallback);

                Instant nextSendAt = computeNextSendAt(report.frequence(), now);
                persistence_port.save(report.withNextSendAt(nextSendAt));
                log.info("Rapport {} envoyé. Prochain: {}", report.id(), nextSendAt);

            } catch (Exception e) {
                log.error("Erreur lors de l'envoi du rapport " + report.id(), e);
            }
        }
    }

    private Map<String, String> buildPlageDate(String frequence, Instant now) {
        Instant debut;
        if ("quotidien".equalsIgnoreCase(frequence)) {
            debut = now.minus(1, ChronoUnit.DAYS);
        } else if ("mensuel".equalsIgnoreCase(frequence)) {
            debut = now.minus(30, ChronoUnit.DAYS);
        } else {
            debut = now.minus(7, ChronoUnit.DAYS);
        }
        return Map.of("debut", debut.toString(), "fin", now.toString());
    }

    private Instant computeNextSendAt(String frequence, Instant from) {
        return switch (frequence.toLowerCase()) {
            case "quotidien" -> from.plus(1, ChronoUnit.DAYS);
            case "mensuel" -> from.plus(30, ChronoUnit.DAYS);
            default -> from.plus(7, ChronoUnit.DAYS);
        };
    }
}
