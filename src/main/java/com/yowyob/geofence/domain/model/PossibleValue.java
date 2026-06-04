package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * A possible value declared on a STRING parameter. Each value may optionally
 * trigger an alert when received.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public final class PossibleValue {

    private static final Pattern ALLOWED = Pattern.compile("^[\\p{L}\\p{Nd}_\\- ]+$");

    private final UUID id;
    private final UUID stringParameterId;
    private final String value;
    private boolean triggersAlert;
    private final Instant createdAt;

    public PossibleValue(
            UUID id,
            UUID stringParameterId,
            String value,
            boolean triggersAlert,
            Instant createdAt
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Possible value ID cannot be null");
        }
        if (stringParameterId == null) {
            throw new IllegalArgumentException("String parameter ID cannot be null");
        }
        validateValue(value);
        this.id = id;
        this.stringParameterId = stringParameterId;
        this.value = value.trim();
        this.triggersAlert = triggersAlert;
        this.createdAt = createdAt;
    }

    public static PossibleValue create(UUID stringParameterId, String value, boolean triggersAlert) {
        return new PossibleValue(UUID.randomUUID(), stringParameterId, value, triggersAlert, Instant.now());
    }

    private static void validateValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidRuleConfigurationException("Possible value cannot be empty");
        }
        String trimmed = value.trim();
        if (trimmed.length() > 100) {
            throw new InvalidRuleConfigurationException("Possible value cannot exceed 100 characters");
        }
        if (!ALLOWED.matcher(trimmed).matches()) {
            throw new InvalidRuleConfigurationException(
                    "Possible value contains forbidden characters (allowed: letters, digits, '_', '-', space)"
            );
        }
    }

    /** Case-insensitive normalized form used to enforce uniqueness. */
    public String normalized() {
        return value.trim().toLowerCase();
    }

    public void setTriggersAlert(boolean triggersAlert) {
        this.triggersAlert = triggersAlert;
    }

    public UUID id() {
        return id;
    }

    public UUID stringParameterId() {
        return stringParameterId;
    }

    public String value() {
        return value;
    }

    public boolean triggersAlert() {
        return triggersAlert;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
