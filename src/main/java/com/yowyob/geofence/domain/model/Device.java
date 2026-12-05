package com.yowyob.geofence.domain.model;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a device attached to a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class Device {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String API_KEY_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";

    /** Interval used when a caller does not care (internal/template callers). */
    public static final int DEFAULT_TRANSMISSION_INTERVAL_SECONDS = 30;

    /** Lower bound accepted for the transmission interval, in seconds. */
    public static final int MIN_TRANSMISSION_INTERVAL_SECONDS = 5;

    /** Upper bound accepted for the transmission interval, in seconds (24 h). */
    public static final int MAX_TRANSMISSION_INTERVAL_SECONDS = 86_400;

    private final UUID id;
    private final UUID object_id;
    private String name;
    private String api_key;
    private final DeviceType type;
    private final int transmission_interval_seconds;
    private boolean active;
    private final Instant created_at;
    private Instant updated_at;

    /**
     * Legacy-friendly constructor: a device built without an explicit kind nor
     * interval is a {@code mobile_app} device sending every 30 seconds. Kept so
     * that existing tests and fixtures keep compiling; production code goes
     * through {@link #create(UUID, String, DeviceType, int)}.
     */
    public Device(
            UUID id,
            UUID object_id,
            String name,
            String api_key,
            boolean active,
            Instant created_at,
            Instant updated_at
    ) {
        this(id, object_id, name, api_key, DeviceType.defaultType(),
                DEFAULT_TRANSMISSION_INTERVAL_SECONDS, active, created_at, updated_at);
    }

    public Device(
            UUID id,
            UUID object_id,
            String name,
            String api_key,
            DeviceType type,
            boolean active,
            Instant created_at,
            Instant updated_at
    ) {
        this(id, object_id, name, api_key, type,
                DEFAULT_TRANSMISSION_INTERVAL_SECONDS, active, created_at, updated_at);
    }

    public Device(
            UUID id,
            UUID object_id,
            String name,
            String api_key,
            DeviceType type,
            int transmission_interval_seconds,
            boolean active,
            Instant created_at,
            Instant updated_at
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Device ID cannot be null");
        }
        if (object_id == null) {
            throw new IllegalArgumentException("Object ID cannot be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Device name cannot be null or empty");
        }
        this.id = id;
        this.object_id = object_id;
        this.name = name;
        this.api_key = api_key;
        this.type = type == null ? DeviceType.MOBILE_APP : type;
        this.transmission_interval_seconds = validateInterval(transmission_interval_seconds);
        this.active = active;
        this.created_at = created_at;
        this.updated_at = updated_at;
    }

    /**
     * Creates a device of the given kind, imposing its transmission interval.
     *
     * <p>Decision A5: the kind is fixed at creation time and never changes
     * afterwards — it drives the whole device profile. The interval is fixed too
     * (L6): it is always carried by the QR payload, so the mobile app never has
     * to guess a local frequency.</p>
     */
    public static Device create(UUID object_id, String name, DeviceType type, int transmission_interval_seconds) {
        Instant now = Instant.now();
        return new Device(UUID.randomUUID(), object_id, name, generateApiKey(), type,
                transmission_interval_seconds, true, now, now);
    }

    /** Creates a device of the given kind with the default transmission interval. */
    public static Device create(UUID object_id, String name, DeviceType type) {
        return create(object_id, name, type, DEFAULT_TRANSMISSION_INTERVAL_SECONDS);
    }

    /** Creates a device of the default kind ({@link DeviceType#MOBILE_APP}). */
    public static Device create(UUID object_id, String name) {
        return create(object_id, name, DeviceType.MOBILE_APP, DEFAULT_TRANSMISSION_INTERVAL_SECONDS);
    }

    private static int validateInterval(int seconds) {
        if (seconds < MIN_TRANSMISSION_INTERVAL_SECONDS || seconds > MAX_TRANSMISSION_INTERVAL_SECONDS) {
            throw new IllegalArgumentException(
                    "Transmission interval must be between " + MIN_TRANSMISSION_INTERVAL_SECONDS
                            + " and " + MAX_TRANSMISSION_INTERVAL_SECONDS + " seconds, got " + seconds);
        }
        return seconds;
    }

    private static String generateApiKey() {
        StringBuilder builder = new StringBuilder("dev_");
        for (int i = 0; i < 20; i++) {
            builder.append(API_KEY_ALPHABET.charAt(SECURE_RANDOM.nextInt(API_KEY_ALPHABET.length())));
        }
        return builder.toString();
    }

    public UUID id() {
        return id;
    }

    public UUID object_id() {
        return object_id;
    }

    public String name() {
        return name;
    }

    public String api_key() {
        return api_key;
    }

    public DeviceType type() {
        return type;
    }

    /** Whether this device may be paired with a QR code (decision A8). */
    public boolean supportsQrCode() {
        return type.supportsQrCode();
    }

    /**
     * Interval between two measurement batches, in seconds.
     *
     * <p>L6: this value is mandatory and always emitted in the QR payload, so the
     * mobile app never falls back on a local, unmanaged frequency.</p>
     */
    public int transmission_interval_seconds() {
        return transmission_interval_seconds;
    }

    public boolean isActive() {
        return active;
    }

    public Instant created_at() {
        return created_at;
    }

    public Instant updated_at() {
        return updated_at;
    }

    public void updateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Device name cannot be null or empty");
        }
        this.name = name;
        this.updated_at = Instant.now();
    }

    public void deactivate() {
        this.active = false;
        this.updated_at = Instant.now();
    }

    public void activate() {
        this.active = true;
        this.updated_at = Instant.now();
    }

    public void regenerateApiKey() {
        this.api_key = generateApiKey();
        this.updated_at = Instant.now();
    }

    /**
     * Returns a new Device instance with updated type, interval and/or name.
     * Used by PATCH /v1/objets/{id}/appareil — avoids delete+recreate which
     * would violate the uq_devices_one_per_object unique constraint.
     * The device remains active regardless of its previous state.
     */
    public Device withSettings(DeviceType new_type, int new_interval, String new_name) {
        return new Device(
                this.id,
                this.object_id,
                new_name != null ? new_name : this.name,
                this.api_key,
                new_type != null ? new_type : this.type,
                new_interval,
                true,   // always keep active — PATCH never deactivates a device
                this.created_at,
                Instant.now()
        );
    }
}
