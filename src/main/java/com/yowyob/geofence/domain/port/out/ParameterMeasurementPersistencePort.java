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

    Optional<ParameterMeasurement> findLatestByParameterId(UUID parameterId);

    /** Date of the latest measurement of each object of a platform; objects never measured are absent. */
    Map<UUID, Instant> findLatestDateByObject(UUID platformId);

    /** Date of the latest measurement of one object, empty when it was never measured. */
    Optional<Instant> findLatestDate(UUID objectId);

    /** Measurements for a parameter within a time range, oldest first (history). */
    List<ParameterMeasurement> findByParameterIdBetween(UUID parameterId, Instant from, Instant to);

    /** The {@code limit} oldest measurements of a time range, oldest first. */
    List<ParameterMeasurement> findFirstBetween(UUID parameterId, Instant from, Instant to, int limit);

    /** The {@code limit} most recent measurements of a time range, oldest first. */
    List<ParameterMeasurement> findLastBetween(UUID parameterId, Instant from, Instant to, int limit);

    /**
     * At most {@code limit} measurements spread over a whole time range, oldest first. Peaks
     * are kept: each slice gives its lowest and highest numeric value (or its first and last
     * reading for the other types). Everything is returned when it fits in {@code limit}.
     */
    List<ParameterMeasurement> findSampledBetween(UUID parameterId, Instant from, Instant to, int limit);

    long countBetween(UUID parameterId, Instant from, Instant to);

    /** Sum of {@code occurrence_count} for all measurements in {@code [from, to)} UTC. */
    long sumOccurrenceCountBetween(Instant from, Instant to);

    /** Sum of {@code occurrence_count} for measurements of objects belonging to a specific platform. */
    long sumOccurrenceCountByPlatformIdBetween(UUID platformId, Instant from, Instant to);

    /** Delete all measurements for a given parameter (used on parameter deletion). */
    void deleteAllByParameterId(UUID parameterId);
}
