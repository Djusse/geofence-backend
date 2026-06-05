package com.yowyob.geofence.domain.model;

/**
 * Result returned by a type-specific measurement storage agent.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record MeasurementStorageResult(
        ParameterMeasurement effectiveMeasurement,
        StorageOutcome outcome,
        String reason
) {
    public static MeasurementStorageResult stored(ParameterMeasurement measurement) {
        return new MeasurementStorageResult(measurement, StorageOutcome.STORED, null);
    }

    public static MeasurementStorageResult aggregated(ParameterMeasurement measurement) {
        return new MeasurementStorageResult(measurement, StorageOutcome.AGGREGATED, null);
    }

    public static MeasurementStorageResult skipped(ParameterMeasurement measurement, String reason) {
        return new MeasurementStorageResult(measurement, StorageOutcome.SKIPPED_STORAGE, reason);
    }
}
