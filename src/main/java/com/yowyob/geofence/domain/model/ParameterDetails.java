package com.yowyob.geofence.domain.model;

/**
 * Optional information attached to a parameter.
 *
 * @param unit     unit shown next to the values (e.g. "°C")
 * @param sensorId phone sensor feeding the parameter (e.g. "gps_vitesse")
 */
public record ParameterDetails(String unit, String sensorId) {

    public static final ParameterDetails NONE = new ParameterDetails(null, null);
    private static final int MAX_UNIT = 20;
    private static final int MAX_SENSOR = 50;

    public ParameterDetails {
        unit = clean(unit, MAX_UNIT, "unite");
        sensorId = clean(sensorId, MAX_SENSOR, "capteurMobileId");
    }

    private static String clean(String value, int max, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new IllegalArgumentException(field + " ne peut pas dépasser " + max + " caractères.");
        }
        return trimmed;
    }
}
