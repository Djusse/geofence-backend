package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ParameterMeasurement;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for the measurement time series.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface ParameterMeasurementPersistencePort {

    ParameterMeasurement save(ParameterMeasurement measurement);

    /** Increments {@code occurrence_count} and updates {@code recorded_at} on an existing STRING row. */
    ParameterMeasurement incrementOccurrence(UUID measurementId, Instant recordedAt);

    Optional<ParameterMeasurement> findLatestByParameterId(UUID parameterId);

    /** Date of the latest measurement of each object of a platform; objects never measured are absent. */
    Map<UUID, Instant> findLatestDateByObject(UUID platformId);

    /** Date of the latest measurement of one object, empty when it was never measured. */
    Optional<Instant> findLatestDate(UUID objectId);

    /** Measurements for a parameter recorded at or after {@code since}, oldest first. */
    List<ParameterMeasurement> findByParameterIdSince(UUID parameterId, Instant since);

    /** Measurements for a parameter within a time range, oldest first (history). */
    List<ParameterMeasurement> findByParameterIdBetween(UUID parameterId, Instant from, Instant to);

    /** Sum of {@code occurrence_count} for all measurements in {@code [from, to)} UTC. */
    long sumOccurrenceCountBetween(Instant from, Instant to);

    /** Sum of {@code occurrence_count} for measurements of objects belonging to a specific platform. */
    long sumOccurrenceCountByPlatformIdBetween(UUID platformId, Instant from, Instant to);

    /** Delete all measurements for a given parameter (used on parameter deletion). */
    void deleteAllByParameterId(UUID parameterId);
}
