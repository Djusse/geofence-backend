package com.yowyob.geofence.infrastructure.adapter.out.notification;

import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Real SMTP email sender adapter using JavaMailSender.
 * Backed by Spring Mail configuration.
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

    public SmtpEmailSenderAdapter(JavaMailSender mailSender) {
        this.mailSender = mailSender;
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
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setFrom("maternicareiot@gmail.com", "Geofence");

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
