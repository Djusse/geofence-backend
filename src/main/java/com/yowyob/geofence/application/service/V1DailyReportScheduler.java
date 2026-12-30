package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.SystemSettings;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.CroissanceInscriptionV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesGlobalesV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.TendanceJournaliereV1;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Envoie chaque matin au superAdmin le bilan de la veille (jour UTC), si l'option est activée
 * dans l'écran Paramètres.
 *
 * @author Yowyob Geofence Team
 * @since 2026-12-26
 */
@Component
public class V1DailyReportScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(V1DailyReportScheduler.class);

    private final V1SystemSettingsService settings_service;
    private final V1PlatformStatsService stats_service;
    private final ManageAlertsUseCase manage_alerts;
    private final EmailSenderPort email_sender;
    private final UserPersistencePort users;
    private final String frontend_url;

    public V1DailyReportScheduler(
            V1SystemSettingsService settings_service,
            V1PlatformStatsService stats_service,
            ManageAlertsUseCase manage_alerts,
            EmailSenderPort email_sender,
            UserPersistencePort users,
            @Value("${geofence.frontend-url:http://localhost:3000}") String frontend_url
    ) {
        this.settings_service = settings_service;
        this.stats_service = stats_service;
        this.manage_alerts = manage_alerts;
        this.email_sender = email_sender;
        this.users = users;
        this.frontend_url = frontend_url.replaceAll("/+$", "");
    }

    @Scheduled(cron = "${geofence.daily-report.cron:0 0 7 * * *}", zone = "${geofence.daily-report.zone:Europe/Paris}")
    public void sendDailyReport() {
        try {
            SystemSettings settings = settings_service.loadOrInitialize();
            if (settings.envoyerRapportJournalier()) {
                send(settings.emailRapportJournalier(), LocalDate.now(ZoneOffset.UTC).minusDays(1));
            }
        } catch (RuntimeException exception) {
            LOG.warn("Rapport journalier non envoyé : {}", exception.getMessage());
        }
    }

    void send(String recipient, LocalDate day) {
        StatistiquesGlobalesV1 stats = stats_service.computeGlobalStats();
        String key = day.toString();
        Instant from = day.atStartOfDay().toInstant(ZoneOffset.UTC);
        long alerts = manage_alerts.summary(new AlertFilter(
                null, null, null, null, null, null, null, null, null, from, from.plusSeconds(86400))).total();
        long measures = stats.volumeMesures30j().stream()
                .filter(point -> key.equals(point.date())).mapToLong(TendanceJournaliereV1::volume).sum();
        long platforms = stats.croissanceInscriptions30j().stream()
                .filter(point -> key.equals(point.date())).mapToLong(CroissanceInscriptionV1::plateformes).sum();
        long individuals = stats.croissanceInscriptions30j().stream()
                .filter(point -> key.equals(point.date())).mapToLong(CroissanceInscriptionV1::particuliers).sum();

        Messages.Lang lang = users.findByEmail(recipient)
                .map(user -> Messages.fromTag(user.getLocale()))
                .orElse(Messages.Lang.FR);
        Map<String, Long> rows = new LinkedHashMap<>();
        rows.put(Messages.pick(lang, "Mesures reçues", "Measurements received"), measures);
        rows.put(Messages.pick(lang, "Alertes déclenchées", "Alerts raised"), alerts);
        rows.put(Messages.pick(lang, "Nouvelles plateformes", "New platforms"), platforms);
        rows.put(Messages.pick(lang, "Nouveaux particuliers", "New individuals"), individuals);
        rows.put(Messages.pick(lang, "Plateformes actives", "Active platforms"), stats.plateformesActives());
        rows.put(Messages.pick(lang, "Particuliers actifs", "Active individuals"), stats.particuliersActifs());
        rows.put(Messages.pick(lang, "Objets surveillés", "Monitored objects"), stats.objetsSurveilles());
        rows.put(Messages.pick(lang, "Comptes suspendus", "Suspended accounts"), stats.comptesSuspendus());

        String title = Messages.pick(lang, "Rapport journalier Yowfencer", "Yowfencer daily report");
        StringBuilder html = new StringBuilder("<table style=\"width:100%;border-collapse:collapse;font-size:14px;\">");
        StringBuilder text = new StringBuilder(title + " " + Messages.pick(lang, "du ", "for ") + key + "\n\n");
        rows.forEach((label, value) -> {
            html.append("<tr><td style=\"padding:10px 0;border-bottom:1px solid #e2e8f0;\">").append(label)
                    .append("</td><td style=\"padding:10px 0;border-bottom:1px solid #e2e8f0;text-align:right;font-weight:bold;\">")
                    .append(value).append("</td></tr>");
            text.append(label).append(Messages.pick(lang, " : ", ": ")).append(value).append('\n');
        });
        html.append("</table>");

        String subject = title + " — " + key;
        email_sender.sendHtml(recipient, subject, EmailTemplateHelper.buildHtmlEmail(lang,
                subject, Messages.pick(lang, "Rapport du ", "Report for ") + key,
                Messages.pick(lang, "Voici l'activité de la plateforme sur la journée.", "Here is the platform activity for the day."),
                html.toString(), Messages.pick(lang, "Ouvrir le tableau de bord", "Open the dashboard"),
                frontend_url + "/dashboard"), text.toString());
        LOG.info("Rapport journalier du {} transmis à l'envoi.", key);
    }
}
