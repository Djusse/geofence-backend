package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.SystemAlert;
import com.yowyob.geofence.domain.model.SystemAlertType;
import com.yowyob.geofence.domain.model.SystemSettings;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.SystemAlertPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AlerteSystemeV1;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Evaluates platform thresholds and exposes SuperAdmin system alerts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1SystemAlertService {

    private static final Duration NOTIFICATION_COOLDOWN = Duration.ofMinutes(15);
    private static final int LIST_LIMIT = 100;
    private static final String CIBLE_PLATEFORME = "plateforme";

    private final V1SystemSettingsService v1_system_settings_service;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;
    private final ManageAlertsUseCase manage_alerts_use_case;
    private final SystemAlertPersistencePort system_alert_persistence_port;
    private final EmailSenderPort email_sender_port;
    private final UserPersistencePort user_persistence_port;
    private final String frontend_url;

    public V1SystemAlertService(
            V1SystemSettingsService v1_system_settings_service,
            ParameterMeasurementPersistencePort measurement_persistence_port,
            ManageAlertsUseCase manage_alerts_use_case,
            SystemAlertPersistencePort system_alert_persistence_port,
            EmailSenderPort email_sender_port,
            UserPersistencePort user_persistence_port,
            @Value("${geofence.frontend-url:http://localhost:3000}") String frontend_url
    ) {
        this.v1_system_settings_service = v1_system_settings_service;
        this.measurement_persistence_port = measurement_persistence_port;
        this.manage_alerts_use_case = manage_alerts_use_case;
        this.system_alert_persistence_port = system_alert_persistence_port;
        this.email_sender_port = email_sender_port;
        this.user_persistence_port = user_persistence_port;
        this.frontend_url = frontend_url == null || frontend_url.isBlank()
                ? "http://localhost:3000"
                : frontend_url.replaceAll("/+$", "");
    }

    public List<AlerteSystemeV1> listAndEvaluate() {
        evaluateThresholds();
        return system_alert_persistence_port.findRecent(LIST_LIMIT).stream()
                .map(V1SystemAlertService::toV1)
                .toList();
    }

    public void evaluateThresholds() {
        SystemSettings settings = v1_system_settings_service.loadOrInitialize();
        Instant now = Instant.now();
        evaluateMeasureRate(settings, now.minusSeconds(60), now);
        Instant start_of_day = startOfUtcDay(LocalDate.now(ZoneOffset.UTC));
        evaluateDailyAlertRate(settings, start_of_day, start_of_day.plusSeconds(86400));
    }

    private void evaluateMeasureRate(SystemSettings settings, Instant from, Instant to) {
        long current = measurement_persistence_port.sumOccurrenceCountBetween(from, to);
        long threshold = settings.seuilMesuresParMinuteGlobal();
        String message = String.format(
                "Débit d'ingestion élevé : %d mesures/min (seuil %d).",
                current,
                threshold
        );
        syncThresholdAlert(SystemAlertType.SEUIL_MESURES_MINUTE, message, current, threshold);
    }

    private void evaluateDailyAlertRate(SystemSettings settings, Instant from, Instant to) {
        AlertFilter filter = new AlertFilter(
                null, null, null, null, null, null, null, null, null, from, to
        );
        long current = manage_alerts_use_case.summary(filter).total();
        long threshold = settings.seuilAlertesParJourGlobal();
        String message = String.format(
                "Volume d'alertes métier élevé : %d alertes aujourd'hui (seuil %d).",
                current,
                threshold
        );
        syncThresholdAlert(SystemAlertType.SEUIL_ALERTES_JOUR, message, current, threshold);
    }

    private void syncThresholdAlert(
            String alert_type,
            String message,
            long current_value,
            long threshold_value
    ) {
        if (current_value >= threshold_value) {
            openOrUpdateAlert(alert_type, message, current_value, threshold_value);
            return;
        }
        system_alert_persistence_port.findOpenByType(alert_type).ifPresent(open -> {
            system_alert_persistence_port.save(open.resolve());
        });
    }

    private void openOrUpdateAlert(
            String alert_type,
            String message,
            long current_value,
            long threshold_value
    ) {
        SystemSettings settings = v1_system_settings_service.loadOrInitialize();
        SystemAlert alert = system_alert_persistence_port.findOpenByType(alert_type)
                .map(existing -> existing.withMetrics(current_value, threshold_value, message))
                .orElseGet(() -> SystemAlert.open(
                        alert_type,
                        message,
                        CIBLE_PLATEFORME,
                        current_value,
                        threshold_value
                ));
        alert = system_alert_persistence_port.save(alert);
        if (shouldNotify(alert)) {
            notifySuperAdmin(settings, alert);
            system_alert_persistence_port.save(alert.markNotified());
        }
    }

    private boolean shouldNotify(SystemAlert alert) {
        if (alert.lastNotifiedAt() == null) {
            return true;
        }
        return alert.lastNotifiedAt().plus(NOTIFICATION_COOLDOWN).isBefore(Instant.now());
    }

    private void notifySuperAdmin(SystemSettings settings, SystemAlert alert) {
        Messages.Lang lang = user_persistence_port.findByEmail(settings.emailAlerteSysteme())
                .map(user -> Messages.fromTag(user.getLocale()))
                .orElse(Messages.Lang.FR);
        String subject = Messages.pick(lang, "[Yowfencer] Alerte système — ", "[Yowfencer] System alert — ")
                + alert.alertType();
        String message = Messages.translate(alert.message(), lang);
        String textFallback = Messages.pick(lang, """
                Une alerte système a été déclenchée sur la plateforme Yowfencer.

                Type : %s
                Message : %s
                Valeur actuelle : %d
                Seuil configuré : %d

                Consultez le tableau de bord SuperAdmin pour plus de détails.
                """, """
                A system alert was raised on the Yowfencer platform.

                Type: %s
                Message: %s
                Current value: %d
                Configured threshold: %d

                See the SuperAdmin dashboard for more details.
                """).formatted(
                alert.alertType(),
                message,
                alert.currentValue(),
                alert.thresholdValue()
        );

        String htmlContent = """
            <div style="background-color: #fff1f2; border: 1px solid #fecdd3; border-radius: 12px; padding: 24px; margin: 24px 0;">
                <h3 style="margin-top: 0; color: #991b1b; font-size: 16px; border-bottom: 2px solid #fecdd3; padding-bottom: 8px; font-weight: bold;">%s</h3>
                <table style="width: 100%%; border-collapse: collapse; font-size: 14px;">
                    <tr><td style="padding: 10px 0; font-weight: bold; color: #991b1b; border-bottom: 1px solid #fecdd3; width: 40%%;">%s</td><td style="padding: 10px 0; color: #1e293b; border-bottom: 1px solid #fecdd3;">%s</td></tr>
                    <tr><td style="padding: 10px 0; font-weight: bold; color: #991b1b; border-bottom: 1px solid #fecdd3;">%s</td><td style="padding: 10px 0; color: #1e293b; border-bottom: 1px solid #fecdd3;">%s</td></tr>
                    <tr><td style="padding: 10px 0; font-weight: bold; color: #991b1b; border-bottom: 1px solid #fecdd3;">%s</td><td style="padding: 10px 0; color: #ef4444; font-weight: bold; border-bottom: 1px solid #fecdd3;">%d</td></tr>
                    <tr><td style="padding: 10px 0; font-weight: bold; color: #991b1b;">%s</td><td style="padding: 10px 0; color: #1e293b;">%d</td></tr>
                </table>
            </div>
            """.formatted(
                Messages.pick(lang, "Détails de l'alerte", "Alert details"),
                "Type", alert.alertType(),
                "Message", message,
                Messages.pick(lang, "Valeur actuelle", "Current value"), alert.currentValue(),
                Messages.pick(lang, "Seuil configuré", "Configured threshold"), alert.thresholdValue()
            );

        String htmlBody = EmailTemplateHelper.buildHtmlEmail(
                lang,
                subject,
                Messages.pick(lang, "Alerte Système Déclenchée", "System alert raised"),
                Messages.pick(lang, "Une limite système a été dépassée. Action requise de la part de l'administration.",
                        "A system limit was exceeded. The administration needs to act."),
                htmlContent,
                Messages.pick(lang, "Gérer l'alerte", "Manage the alert"),
                frontend_url + "/"
        );

        email_sender_port.sendHtml(settings.emailAlerteSysteme(), subject, htmlBody, textFallback);
    }

    private static AlerteSystemeV1 toV1(SystemAlert alert) {
        return new AlerteSystemeV1(
                alert.id(),
                alert.alertType(),
                alert.message(),
                alert.cible(),
                alert.statut(),
                alert.createdAt()
        );
    }

    private static Instant startOfUtcDay(LocalDate day) {
        return day.atStartOfDay().toInstant(ZoneOffset.UTC);
    }
}
