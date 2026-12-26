package com.yowyob.geofence.domain.model.devicemanager;

import com.yowyob.geofence.domain.model.ParameterType;

import java.math.BigDecimal;

/**
 * One value measured by a sensor model.
 *
 * @param key           stable identifier, kept when the measure is renamed
 * @param path          JSON path of the value (latitude for a position)
 * @param longitudePath JSON path of the longitude, positions only
 * @param factor        multiplier applied to the raw value (e.g. 0.1), optional
 * @param offset        amount added after the multiplier, optional
 */
public record ModelMeasure(
        String key,
        String name,
        ParameterType type,
        String unit,
        String path,
        String longitudePath,
        BigDecimal factor,
        BigDecimal offset
) {
    /** Name given to the object parameter; the unit in it also reaches alerts and exports. */
    public String parameterName() {
        return unit == null || unit.isBlank() ? name : name + " (" + unit + ")";
    }
}
