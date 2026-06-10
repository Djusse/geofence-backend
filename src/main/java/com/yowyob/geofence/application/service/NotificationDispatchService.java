package com.yowyob.geofence.application.service;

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

    public NotificationDispatchService(
            WebhookDispatchPort webhook,
            EmailSenderPort email,
            AlertPersistencePort alerts
    ) {
        this.webhook = webhook;
        this.email = email;
        this.alerts = alerts;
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

        if (email_on_failure && recipient.email() != null
                && email.send(recipient.email(), subject(alert), body(alert))) {
            alert.markNotified(NotificationChannel.EMAIL);
        } else {
            alert.markNotificationFailed(NotificationChannel.WEBHOOK, max_attempts);
        }
    }

    private void dispatchEmail(Alert alert, ResolvedRecipient recipient) {
        if (recipient.email() != null && email.send(recipient.email(), subject(alert), body(alert))) {
            alert.markNotified(NotificationChannel.EMAIL);
        } else {
            alert.markNotificationFailed(NotificationChannel.EMAIL, 1);
        }
    }

    private String subject(Alert alert) {
        return "[Geofence] " + alert.severity() + " alert on " + alert.parameterName();
    }

    private String body(Alert alert) {
        return alert.message()
                + "\n\nObject: " + alert.objectId()
                + "\nParameter: " + alert.parameterName()
                + "\nRule: " + alert.ruleType()
                + "\nValue: " + alert.triggeringValue()
                + "\nTime: " + alert.createdAt();
    }
}
