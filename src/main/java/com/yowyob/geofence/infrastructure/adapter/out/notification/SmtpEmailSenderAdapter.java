package com.yowyob.geofence.infrastructure.adapter.out.notification;

import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Real SMTP email sender adapter using JavaMailSender.
 * Backed by Spring Mail configuration.
 *
 * <p>The sender address is <strong>not</strong> hard-coded: most SMTP providers
 * (Gmail included) reject or rewrite a {@code From} that does not match the
 * authenticated account, so it must follow {@code spring.mail.username} unless
 * explicitly overridden with {@code geofence.mail.from}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-08
 */
@Component
@Primary
@ConditionalOnProperty(name = "spring.mail.host")
public class SmtpEmailSenderAdapter implements EmailSenderPort {

    private static final Logger LOG = LoggerFactory.getLogger(SmtpEmailSenderAdapter.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String fromName;

    /**
     * Note : le repli est {@code GEOFENCE_MAIL_USERNAME} et non
     * {@code spring.mail.username}. Ce dernier vaut lui-même
     * {@code ${GEOFENCE_MAIL_USERNAME}} sans valeur par défaut : le référencer
     * ici provoquerait une {@code PlaceholderResolutionException} au démarrage
     * dès que la variable est absente (cas des tests).
     */
    public SmtpEmailSenderAdapter(
            JavaMailSender mailSender,
            @Value("${geofence.mail.from:${GEOFENCE_MAIL_USERNAME:}}") String fromAddress,
            @Value("${geofence.mail.from-name:Yowfencer}") String fromName
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress == null ? "" : fromAddress.trim();
        this.fromName = fromName;
        if (this.fromAddress.isEmpty()) {
            // On ne lève pas d'exception : l'application doit rester démarrable
            // sans email configuré (dev, tests, CI). L'erreur est signalée au
            // moment de l'envoi, avec un message explicite.
            LOG.warn("Aucune adresse d'expedition email configuree. "
                    + "Definir GEOFENCE_MAIL_USERNAME (ou GEOFENCE_MAIL_FROM) : "
                    + "les envois d'emails echoueront.");
        }
    }

    @Override
    public boolean send(String to, String subject, String body) {
        return sendHtml(to, subject, null, body);
    }

    @Override
    public boolean sendHtml(String to, String subject, String htmlBody, String textFallback) {
        if (to == null || to.isBlank()) {
            return false;
        }
        if (fromAddress.isEmpty()) {
            LOG.error("Envoi email impossible vers '{}' : aucune adresse d'expedition. "
                    + "Definir GEOFENCE_MAIL_USERNAME (ou GEOFENCE_MAIL_FROM).", to);
            return false;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setFrom(fromAddress, fromName);

            if (htmlBody != null && !htmlBody.isBlank()) {
                if (textFallback != null && !textFallback.isBlank()) {
                    helper.setText(textFallback, htmlBody);
                } else {
                    helper.setText(htmlBody, true);
                }
            } else {
                helper.setText(textFallback != null ? textFallback : "", false);
            }

            mailSender.send(message);
            LOG.info("EMAIL notification sent via SMTP to='{}' subject='{}'", to, subject);
            return true;
        } catch (Exception e) {
            LOG.error("Failed to send email to='{}' subject='{}'", to, subject, e);
            return false;
        }
    }
}
