package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.Webhook;

/**
 * Output port for delivering an alert to a platform webhook.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface WebhookDispatchPort {

    /**
     * Attempts to deliver the alert, retrying up to a total of {@code maxAttempts} times.
     *
     * @return true if any attempt succeeded
     */
    boolean deliver(Webhook webhook, Alert alert, int maxAttempts);
}
