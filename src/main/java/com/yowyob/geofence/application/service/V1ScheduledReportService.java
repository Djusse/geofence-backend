package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.model.ScheduledReport;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.domain.port.out.ScheduledReportPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RapportPlanifieV1;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Scheduled report management for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
@Transactional
public class V1ScheduledReportService {

    private final ScheduledReportPersistencePort scheduled_report_persistence_port;
    private final EmailSenderPort email_sender_port;
    private final UserPersistencePort user_persistence_port;
    private final String frontend_url;

    public V1ScheduledReportService(
            ScheduledReportPersistencePort scheduled_report_persistence_port,
            EmailSenderPort email_sender_port,
            UserPersistencePort user_persistence_port,
            @Value("${geofence.frontend-url:http://localhost:3000}") String frontend_url
    ) {
        this.scheduled_report_persistence_port = scheduled_report_persistence_port;
        this.email_sender_port = email_sender_port;
        this.user_persistence_port = user_persistence_port;
        this.frontend_url = frontend_url == null || frontend_url.isBlank()
                ? "http://localhost:3000"
                : frontend_url.replaceAll("/+$", "");
    }

    public List<RapportPlanifieV1> listByUser(UUID user_id) {
        return scheduled_report_persistence_port.findAllByUserId(user_id).stream()
                .map(V1ScheduledReportService::toDto)
                .toList();
    }

    public RapportPlanifieV1 create(UUID user_id, Map<String, Object> body) {
        String frequence = requireField(body, "frequence");
        Instant prochain_envoi_at = computeNextSendAt(frequence);
        ScheduledReport report = ScheduledReport.create(
                user_id,
                requireField(body, "titre"),
                requireField(body, "portee"),
                frequence,
                requireField(body, "format"),
                requireField(body, "emailDestinataire"),
                prochain_envoi_at
        );
        ScheduledReport saved = scheduled_report_persistence_port.save(report);
        notifyScheduled(saved);
        return toDto(saved);
    }

    public RapportPlanifieV1 update(UUID user_id, UUID report_id, Map<String, Object> body) {
        ScheduledReport current = scheduled_report_persistence_port.findByIdAndUserId(report_id, user_id)
                .orElseThrow(() -> new IllegalArgumentException("Rapport planifié introuvable: " + report_id));

        ScheduledReport updated = current.withUpdates(
                body.containsKey("titre") ? String.valueOf(body.get("titre")) : null,
                body.containsKey("portee") ? String.valueOf(body.get("portee")) : null,
                body.containsKey("frequence") ? String.valueOf(body.get("frequence")) : null,
                body.containsKey("format") ? String.valueOf(body.get("format")) : null,
                body.containsKey("emailDestinataire") ? String.valueOf(body.get("emailDestinataire")) : null,
                body.containsKey("estActif") ? (Boolean) body.get("estActif") : null
        );
        return toDto(scheduled_report_persistence_port.save(updated));
    }

    public void delete(UUID user_id, UUID report_id) {
        if (scheduled_report_persistence_port.findByIdAndUserId(report_id, user_id).isEmpty()) {
            throw new IllegalArgumentException("Rapport planifié introuvable: " + report_id);
        }
        scheduled_report_persistence_port.deleteByIdAndUserId(report_id, user_id);
    }

    private void notifyScheduled(ScheduledReport report) {
        Messages.Lang lang = user_persistence_port.findById(report.userId())
                .map(user -> Messages.fromTag(user.getLocale()))
                .orElse(Messages.Lang.FR);
        String textFallback = Messages.pick(lang,
                "Votre rapport \"" + report.titre() + "\" a été planifié (fréquence " + report.frequence()
                        + ", format " + report.format() + "). Prochain envoi prévu : " + report.prochainEnvoiAt() + ".",
                "Your report \"" + report.titre() + "\" has been scheduled (frequency "
                        + ReportLabels.of(report.frequence(), lang) + ", format " + report.format()
                        + "). Next delivery: " + report.prochainEnvoiAt() + ".");
        String subject = Messages.pick(lang, "Rapport planifié : ", "Scheduled report: ") + report.titre();

        String htmlContent = """
            <div style="background-color: #f8fafc; border: 1px solid #e2e8f0; border-radius: 12px; padding: 24px; margin: 24px 0;">
                <table style="width: 100%%; border-collapse: collapse; font-size: 14px;">
                    <tr><td style="padding: 8px 0; font-weight: bold; color: #061939; border-bottom: 1px solid #e2e8f0; width: 40%%;">%s</td><td style="padding: 8px 0; color: #475569; border-bottom: 1px solid #e2e8f0;">%s</td></tr>
                    <tr><td style="padding: 8px 0; font-weight: bold; color: #061939; border-bottom: 1px solid #e2e8f0;">%s</td><td style="padding: 8px 0; color: #475569; border-bottom: 1px solid #e2e8f0;">%s</td></tr>
                    <tr><td style="padding: 8px 0; font-weight: bold; color: #061939; border-bottom: 1px solid #e2e8f0;">%s</td><td style="padding: 8px 0; color: #475569; border-bottom: 1px solid #e2e8f0; text-transform: capitalize;">%s</td></tr>
                    <tr><td style="padding: 8px 0; font-weight: bold; color: #061939; border-bottom: 1px solid #e2e8f0;">%s</td><td style="padding: 8px 0; color: #475569; border-bottom: 1px solid #e2e8f0; text-transform: uppercase;">%s</td></tr>
                    <tr><td style="padding: 8px 0; font-weight: bold; color: #061939;">%s</td><td style="padding: 8px 0; color: #475569;">%s</td></tr>
                </table>
            </div>
            """.formatted(
                Messages.pick(lang, "Titre", "Title"), report.titre(),
                Messages.pick(lang, "Portée", "Scope"), ReportLabels.of(report.portee(), lang),
                Messages.pick(lang, "Fréquence", "Frequency"), ReportLabels.of(report.frequence(), lang),
                "Format", report.format(),
                Messages.pick(lang, "Prochain envoi", "Next delivery"), report.prochainEnvoiAt());

        String htmlBody = EmailTemplateHelper.buildHtmlEmail(
                lang,
                subject,
                Messages.pick(lang, "Confirmation de planification", "Schedule confirmation"),
                Messages.pick(lang, "Votre rapport planifié a été configuré avec succès.",
                        "Your scheduled report has been set up successfully."),
                htmlContent,
                Messages.pick(lang, "Accéder au tableau de bord", "Open the dashboard"),
                frontend_url + "/"
        );

        email_sender_port.sendHtml(
                report.emailDestinataire(),
                subject,
                htmlBody,
                textFallback
        );
    }

    private static RapportPlanifieV1 toDto(ScheduledReport report) {
        return new RapportPlanifieV1(
                report.id(),
                report.titre(),
                report.portee(),
                report.frequence(),
                report.format(),
                report.emailDestinataire(),
                report.estActif(),
                report.prochainEnvoiAt(),
                report.createdAt()
        );
    }

    private static String requireField(Map<String, Object> body, String field) {
        Object value = body.get(field);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(field + " est requis.");
        }
        return String.valueOf(value).trim();
    }

    private static Instant computeNextSendAt(String frequence) {
        Instant now = Instant.now();
        return switch (frequence) {
            case "quotidien" -> now.plus(1, ChronoUnit.DAYS);
            case "mensuel" -> now.plus(30, ChronoUnit.DAYS);
            default -> now.plus(7, ChronoUnit.DAYS);
        };
    }
}
