package com.yowyob.geofence.domain.port.out;

/**
 * Output port for sending an email notification.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface EmailSenderPort {

    /**
     * @return true if the message was accepted for delivery
     */
    boolean send(String to, String subject, String body);
}
