package com.yowyob.geofence.domain.port.out;

/**
 * Output port for sending an email notification.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface EmailSenderPort {

    /**
     * Send a plain-text email.
     *
     * @return true if the message was accepted for delivery
     */
    boolean send(String to, String subject, String body);

    /**
     * Send an HTML email with a plain-text fallback.
     * Default implementation falls back to plain text.
     *
     * @return true if the message was accepted for delivery
     */
    default boolean sendHtml(String to, String subject, String htmlBody, String textFallback) {
        return send(to, subject, textFallback);
    }
}
