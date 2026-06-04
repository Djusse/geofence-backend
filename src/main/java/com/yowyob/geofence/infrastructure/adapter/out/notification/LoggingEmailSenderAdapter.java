package com.yowyob.geofence.infrastructure.adapter.out.notification;

import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Email sender that logs the message rather than contacting an SMTP server. This keeps
 * the application self-contained and bootable without mail configuration; it can be
 * replaced by a JavaMailSender-backed adapter without touching the domain.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class LoggingEmailSenderAdapter implements EmailSenderPort {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingEmailSenderAdapter.class);

    @Override
    public boolean send(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            return false;
        }
        LOG.info("EMAIL notification -> to='{}' subject='{}'\n{}", to, subject, body);
        return true;
    }
}
