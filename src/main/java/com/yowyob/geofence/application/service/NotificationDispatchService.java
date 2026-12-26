package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.NotificationChannel;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.port.out.AlertPersistencePort;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.domain.port.out.WebhookDispatchPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Delivers an alert notification through the resolved channel: a platform webhook
 * (with a conditional email fallback on failure) or a direct email. The number of
 * delivery attempts and the email-fallback behaviour are driven by the per-platform
 * webhook settings ({@code nombreTentativesMax}, {@code alerteEmailApresEchec}).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class NotificationDispatchService {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationDispatchService.class);

    private final WebhookDispatchPort webhook;
    private final EmailSenderPort email;
    private final AlertPersistencePort alerts;
    private final UserPersistencePort users;

    public NotificationDispatchService(
            WebhookDispatchPort webhook,
            EmailSenderPort email,
            AlertPersistencePort alerts,
            UserPersistencePort users
    ) {
        this.webhook = webhook;
        this.email = email;
        this.alerts = alerts;
        this.users = users;
    }

    @Transactional
    public Alert dispatch(Alert alert, ResolvedRecipient recipient) {
        switch (recipient.channel()) {
            case WEBHOOK -> dispatchWebhook(alert, recipient);
            case EMAIL -> dispatchEmail(alert, recipient);
            default -> {
                LOG.warn("No notification recipient resolved for alert {} (object {})", alert.id(), alert.objectId());
                alert.markNotificationFailed(NotificationChannel.NONE, 0);
            }
        }
        return alerts.save(alert);
    }

    private void dispatchWebhook(Alert alert, ResolvedRecipient recipient) {
        int max_attempts = recipient.webhook().nombreTentativesMax();
        boolean email_on_failure = recipient.webhook().alerteEmailApresEchec();

        boolean delivered = webhook.deliver(recipient.webhook(), alert, max_attempts);
        if (delivered) {
            alert.markNotified(NotificationChannel.WEBHOOK);
            return;
        }

        LOG.warn("Webhook delivery failed for alert {} after {} attempt(s); email fallback {}",
                alert.id(), max_attempts, email_on_failure ? "enabled" : "disabled");

        Messages.Lang lang = languageOf(alert);
        if (email_on_failure && recipient.email() != null
                && email.sendHtml(recipient.email(), subject(alert, lang), htmlBody(alert, lang), textBody(alert, lang))) {
            alert.markNotified(NotificationChannel.EMAIL);
        } else {
            alert.markNotificationFailed(NotificationChannel.WEBHOOK, max_attempts);
        }
    }

    private void dispatchEmail(Alert alert, ResolvedRecipient recipient) {
        Messages.Lang lang = languageOf(alert);
        if (recipient.email() != null && email.sendHtml(recipient.email(), subject(alert, lang), htmlBody(alert, lang), textBody(alert, lang))) {
            alert.markNotified(NotificationChannel.EMAIL);
        } else {
            alert.markNotificationFailed(NotificationChannel.EMAIL, 1);
        }
    }

    /** Langue du compte qui reçoit l'alerte ; le français à défaut. */
    private Messages.Lang languageOf(Alert alert) {
        return users.findById(alert.ownerUserId())
                .map(user -> Messages.fromTag(user.getLocale()))
                .orElse(Messages.Lang.FR);
    }

    private static String severity(Alert alert, Messages.Lang lang) {
        return switch (alert.severity()) {
            case CRITICAL -> Messages.pick(lang, "critique", "critical");
            case WARNING -> Messages.pick(lang, "avertissement", "warning");
            default -> "information";
        };
    }

    private String subject(Alert alert, Messages.Lang lang) {
        return Messages.pick(lang,
                "[Yowfencer] Alerte " + severity(alert, lang) + " sur " + alert.parameterName(),
                "[Yowfencer] " + severity(alert, lang) + " alert on " + alert.parameterName());
    }

    private String textBody(Alert alert, Messages.Lang lang) {
        return Messages.pick(lang, "ALERTE YOWFENCER - ", "YOWFENCER ALERT - ") + severity(alert, lang) + "\n\n"
                + Messages.translate(alert.message(), lang) + "\n\n"
                + Messages.pick(lang, "Objet : ", "Object ID: ") + alert.objectId() + "\n"
                + Messages.pick(lang, "Paramètre : ", "Parameter: ") + alert.parameterName() + "\n"
                + Messages.pick(lang, "Règle : ", "Rule: ") + alert.ruleType() + "\n"
                + Messages.pick(lang, "Valeur relevée : ", "Trigger value: ") + alert.triggeringValue() + "\n"
                + Messages.pick(lang, "Date : ", "Time: ") + alert.createdAt() + "\n\n"
                + Messages.pick(lang, "Connectez-vous à votre tableau de bord Yowfencer pour plus de détails.",
                        "Log into your Yowfencer dashboard for more details.");
    }

    private String htmlBody(Alert alert, Messages.Lang lang) {
        String color = switch (alert.severity()) {
            case CRITICAL -> "#dc2626"; // red-600
            case WARNING -> "#ea580c"; // orange-600
            default -> "#2563eb"; // blue-600
        };

        return """
            <!DOCTYPE html>
            <html lang="%s">
            <head>
              <meta charset="utf-8">
              <style>
                body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; background-color: #f8fafc; margin: 0; padding: 40px 20px; color: #334155; }
                .container { max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05); }
                .header { background-color: %s; color: white; padding: 32px 24px; text-align: center; }
                .header h1 { margin: 0; font-size: 28px; font-weight: 700; letter-spacing: -0.025em; }
                .header p { margin: 8px 0 0 0; font-size: 16px; opacity: 0.9; }
                .content { padding: 40px 32px; }
                .message { font-size: 20px; font-weight: 600; color: #0f172a; margin-bottom: 32px; text-align: center; line-height: 1.4; }
                .details { background-color: #f8fafc; border: 1px solid #e2e8f0; border-radius: 8px; padding: 24px; margin-bottom: 32px; }
                .details table { width: 100%%; border-collapse: collapse; }
                .details th { text-align: left; padding: 12px 0; color: #64748b; font-weight: 500; font-size: 14px; width: 35%%; border-bottom: 1px dashed #cbd5e1; }
                .details td { text-align: right; padding: 12px 0; color: #0f172a; font-weight: 600; font-size: 14px; border-bottom: 1px dashed #cbd5e1; }
                .details tr:last-child th, .details tr:last-child td { border-bottom: none; padding-bottom: 0; }
                .details tr:first-child th, .details tr:first-child td { padding-top: 0; }
                .value-badge { background-color: #f1f5f9; padding: 4px 8px; border-radius: 4px; border: 1px solid #e2e8f0; font-family: monospace; }
                .footer { background-color: #f8fafc; padding: 24px; text-align: center; color: #94a3b8; font-size: 13px; border-top: 1px solid #e2e8f0; line-height: 1.5; }
                .brand { font-weight: 700; color: #64748b; }
              </style>
            </head>
            <body>
              <div class="container">
                <div class="header">
                  <h1>%s</h1>
                  <p>%s</p>
                </div>
                <div class="content">
                  <div class="message">%s</div>
                  <div class="details">
                    <table>
                      <tr><th>%s</th><td>%s</td></tr>
                      <tr><th>%s</th><td>%s</td></tr>
                      <tr><th>%s</th><td>%s</td></tr>
                      <tr><th>%s</th><td><span class="value-badge">%s</span></td></tr>
                      <tr><th>%s</th><td>%s</td></tr>
                    </table>
                  </div>
                </div>
                <div class="footer">
                  <span class="brand">%s</span><br>
                  %s<br>
                  %s
                </div>
              </div>
            </body>
            </html>
            """.formatted(
                Messages.pick(lang, "fr", "en"),
                color,
                Messages.pick(lang, "Alerte Yowfencer", "Yowfencer Alert"),
                Messages.pick(lang, "Sévérité : ", "Severity: ") + severity(alert, lang),
                Messages.translate(alert.message(), lang),
                Messages.pick(lang, "Objet", "Object ID"), alert.objectId(),
                Messages.pick(lang, "Paramètre", "Parameter"), alert.parameterName(),
                Messages.pick(lang, "Règle déclenchée", "Trigger rule"), alert.ruleType(),
                Messages.pick(lang, "Valeur relevée", "Captured value"), alert.triggeringValue(),
                Messages.pick(lang, "Date", "Time"), alert.createdAt(),
                Messages.pick(lang, "Plateforme de supervision Yowfencer", "Yowfencer Monitoring Platform"),
                Messages.pick(lang, "Alerte automatique générée par vos règles de surveillance.",
                        "This is an automated alert generated by your monitoring rules."),
                Messages.pick(lang, "Connectez-vous à votre tableau de bord pour agir.",
                        "Please log into your dashboard to take action.")
        );
    }
}
