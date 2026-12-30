package com.yowyob.geofence.domain.model.devicemanager;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * A real sensor. It is in stock until a customer enters its activation code.
 *
 * @param parameterIds object parameter fed by each measure key; an entry whose parameter no
 *                     longer exists means the customer deleted it on purpose
 */
public record ManagedDevice(
        UUID id,
        UUID modelId,
        String externalId,
        String label,
        String activationCode,
        boolean enabled,
        UUID objectId,
        Map<String, UUID> parameterIds,
        Instant activatedAt,
        Instant lastContactAt,
        Instant lastMeasureAt,
        Integer battery,
        String lastError,
        Instant createdAt
) {
    /** State shown to people; {@code silentAfterSeconds} depends on the reading frequency. */
    public String status(Instant now, long silentAfterSeconds) {
        if (!enabled) return "desactive";
        if (objectId == null) return "stock";
        if (lastError != null) return "erreur";
        if (lastContactAt == null || (activatedAt != null && lastContactAt.isBefore(activatedAt))) return "en_attente";
        return lastContactAt.isBefore(now.minusSeconds(silentAfterSeconds)) ? "silencieux" : "actif";
    }
}
