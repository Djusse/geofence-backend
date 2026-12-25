package com.yowyob.geofence.domain.model;

import java.util.Locale;
import java.util.Optional;

/**
 * Kind of device attached to a monitored object.
 *
 * <p>Two kinds are supported:
 * <ul>
 *   <li>{@link #MOBILE_APP} — the Yeofencer mobile application running on a
 *       smartphone. Pairing is done by scanning a QR code, and the sensors are
 *       the physical sensors embedded in the phone.</li>
 *   <li>{@link #HARDWARE_SENSOR} — a dedicated hardware probe paired through a
 *       physical provisioning process (serial number). It never uses a QR
 *       code.</li>
 * </ul>
 *
 * @author Yowyob Geofence Team
 * @see plans/plan-plateforme-mobile-qr-envoi-parametres.md §4
 */
public enum DeviceType {

    /** Yeofencer mobile app on a smartphone, paired with a QR code. */
    MOBILE_APP("mobile_app"),

    /** Dedicated hardware sensor, paired by physical provisioning. */
    HARDWARE_SENSOR("hardware_sensor");

    private final String wireValue;

    DeviceType(String wireValue) {
        this.wireValue = wireValue;
    }

    /** Canonical wire value used in JSON payloads and in the database. */
    public String wireValue() {
        return wireValue;
    }

    /** Whether a QR code is meaningful for this device kind. */
    public boolean supportsQrCode() {
        return this == MOBILE_APP;
    }

    /**
     * Kind applied when the caller omits the type. The mobile app is the nominal
     * case (an end user pairing their phone), so it is the safe default.
     */
    public static DeviceType defaultType() {
        return MOBILE_APP;
    }

    /**
     * Resolves a free-form value (JSON body, query param, legacy row) to a
     * known {@link DeviceType}. Tolerates case, spaces, dashes and the enum
     * constant name itself.
     */
    public static Optional<DeviceType> fromValue(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String normalized = raw.trim()
                .toLowerCase(Locale.ROOT)
                .replace(' ', '_')
                .replace('-', '_');
        if (normalized.isEmpty()) {
            return Optional.empty();
        }
        for (DeviceType type : values()) {
            if (type.wireValue.equals(normalized) || type.name().toLowerCase(Locale.ROOT).equals(normalized)) {
                return Optional.of(type);
            }
        }
        return switch (normalized) {
            case "mobile", "smartphone", "application_mobile", "app" -> Optional.of(MOBILE_APP);
            case "hardware", "sensor", "capteur", "capteur_materiel" -> Optional.of(HARDWARE_SENSOR);
            // Legacy / placeholder values written before the Device Manager existed.
            case "generic", "gps_temp_combo", "vibration_sensor", "soil_moisture", "temp_sensor" ->
                    Optional.of(HARDWARE_SENSOR);
            default -> Optional.empty();
        };
    }

    /**
     * Resolves a value or fails with a clear message.
     *
     * @throws IllegalArgumentException when the value is not a known device type
     */
    public static DeviceType parse(String raw) {
        return fromValue(raw).orElseThrow(() -> new IllegalArgumentException(
                "Unknown device type: '" + raw + "'. Expected one of: mobile_app, hardware_sensor."
        ));
    }
}
