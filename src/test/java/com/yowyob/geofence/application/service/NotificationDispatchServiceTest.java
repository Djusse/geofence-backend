package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.NotificationChannel;
import com.yowyob.geofence.domain.model.NotificationStatus;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.domain.port.out.AlertPersistencePort;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.domain.port.out.WebhookDispatchPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NotificationDispatchServiceTest {

    private WebhookDispatchPort webhook;
    private EmailSenderPort email;
    private AlertPersistencePort alerts;
    private NotificationDispatchService service;
    private Alert alert;

    @BeforeEach
    void setUp() {
        webhook = mock(WebhookDispatchPort.class);
        email = mock(EmailSenderPort.class);
        alerts = mock(AlertPersistencePort.class);
        service = new NotificationDispatchService(webhook, email, alerts, mock(UserPersistencePort.class));
        when(alerts.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UUID objectId = UUID.randomUUID();
        ObjectParameter param = new NumericParameter(UUID.randomUUID(), objectId, "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        alert = Alert.raise(objectId, UUID.randomUUID(), param, UUID.randomUUID(), UUID.randomUUID(), UserRole.DEVELOPER,
                new RuleViolation(RuleType.SIMPLE_THRESHOLD, Severity.WARNING, "25", "above"));
    }

    private Webhook activeWebhook() {
        return new Webhook("http://localhost:9", "secret", true, Instant.now());
    }

    @Test
    void webhookSuccessMarksSent() {
        when(webhook.deliver(any(), any(), anyInt())).thenReturn(true);
        ResolvedRecipient recipient = new ResolvedRecipient(
                UUID.randomUUID(), UUID.randomUUID(), UserRole.DEVELOPER,
                NotificationChannel.WEBHOOK, activeWebhook(), "dev@x.io"
        );
        Alert result = service.dispatch(alert, recipient);
        assertThat(result.notificationChannel()).isEqualTo(NotificationChannel.WEBHOOK);
        assertThat(result.notificationStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void webhookFailureFallsBackToEmail() {
        when(webhook.deliver(any(), any(), anyInt())).thenReturn(false);
        when(email.sendHtml(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        ResolvedRecipient recipient = new ResolvedRecipient(
                UUID.randomUUID(), UUID.randomUUID(), UserRole.DEVELOPER,
                NotificationChannel.WEBHOOK, activeWebhook(), "dev@x.io"
        );
        Alert result = service.dispatch(alert, recipient);
        assertThat(result.notificationChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(result.notificationStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void emailChannelMarksSent() {
        when(email.sendHtml(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        ResolvedRecipient recipient = new ResolvedRecipient(
                UUID.randomUUID(), UUID.randomUUID(), UserRole.DEVELOPER,
                NotificationChannel.EMAIL, null, "dev@x.io"
        );
        Alert result = service.dispatch(alert, recipient);
        assertThat(result.notificationChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(result.notificationStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void noRecipientMarksFailed() {
        ResolvedRecipient recipient = ResolvedRecipient.none(UUID.randomUUID());
        Alert result = service.dispatch(alert, recipient);
        assertThat(result.notificationStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(result.notificationChannel()).isEqualTo(NotificationChannel.NONE);
    }
}
