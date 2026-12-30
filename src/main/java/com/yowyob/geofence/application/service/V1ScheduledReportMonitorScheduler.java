package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.i18n.Messages;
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

                Messages.Lang lang = Messages.fromTag(user.getLocale());
                String subject = Messages.pick(lang, "Rapport planifié : ", "Scheduled report: ") + report.titre();
                
                String portee = ReportLabels.of(genere.portee(), lang);
                String textFallback = Messages.pick(lang,
                        "Bonjour,\n\nVoici votre rapport planifié généré le " + genere.genereLe() + ".\n"
                                + "Portée : " + portee + "\n"
                                + "Période : du " + genere.plageDate().debut() + " au " + genere.plageDate().fin() + "\n\n"
                                + "Résumé :\n"
                                + " - Objets concernés : " + genere.statistiques().objetsConcernes() + "\n"
                                + " - Total mesures : " + genere.statistiques().nombreMesures() + "\n"
                                + " - Total alertes : " + genere.statistiques().nombreAlertes() + "\n\n"
                                + "Cordialement,\nL'équipe Yowfencer",
                        "Hello,\n\nHere is your scheduled report generated on " + genere.genereLe() + ".\n"
                                + "Scope: " + portee + "\n"
                                + "Period: from " + genere.plageDate().debut() + " to " + genere.plageDate().fin() + "\n\n"
                                + "Summary:\n"
                                + " - Objects covered: " + genere.statistiques().objetsConcernes() + "\n"
                                + " - Total measurements: " + genere.statistiques().nombreMesures() + "\n"
                                + " - Total alerts: " + genere.statistiques().nombreAlertes() + "\n\n"
                                + "Kind regards,\nThe Yowfencer team");

                String htmlContent = """
                    <div style="background-color: #f8fafc; border: 1px solid #e2e8f0; border-radius: 12px; padding: 24px; margin: 24px 0;">
                        <h3 style="margin-top: 0; color: #061939; font-size: 16px; border-bottom: 2px solid #e2e8f0; padding-bottom: 8px; font-weight: bold;">%s</h3>
                        <table style="width: 100%%; border-collapse: collapse; font-size: 14px;">
                            <tr><td style="padding: 10px 0; font-weight: bold; color: #061939; border-bottom: 1px solid #e2e8f0; width: 50%%;">%s</td><td style="padding: 10px 0; color: #475569; border-bottom: 1px solid #e2e8f0;">%d</td></tr>
                            <tr><td style="padding: 10px 0; font-weight: bold; color: #061939; border-bottom: 1px solid #e2e8f0;">%s</td><td style="padding: 10px 0; color: #475569; border-bottom: 1px solid #e2e8f0;">%d</td></tr>
                            <tr><td style="padding: 10px 0; font-weight: bold; color: #061939;">%s</td><td style="padding: 10px 0; color: #ef4444; font-weight: bold;">%d</td></tr>
                        </table>
                    </div>
                    """.formatted(
                            Messages.pick(lang, "Résumé de la période", "Period summary"),
                            Messages.pick(lang, "Objets concernés", "Objects covered"),
                            genere.statistiques().objetsConcernes(),
                            Messages.pick(lang, "Total mesures", "Total measurements"),
                            genere.statistiques().nombreMesures(),
                            Messages.pick(lang, "Total alertes", "Total alerts"),
                            genere.statistiques().nombreAlertes()
                    );

                String htmlBody = EmailTemplateHelper.buildHtmlEmail(
                        lang,
                        subject,
                        Messages.pick(lang, "Votre rapport est prêt", "Your report is ready"),
                        Messages.pick(lang,
                                "Voici le résumé de votre rapport planifié généré le " + genere.genereLe() + " (Portée : " + portee + ").",
                                "Here is the summary of your scheduled report generated on " + genere.genereLe() + " (Scope: " + portee + ")."),
                        htmlContent,
                        Messages.pick(lang, "Consulter les rapports", "View reports"),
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
