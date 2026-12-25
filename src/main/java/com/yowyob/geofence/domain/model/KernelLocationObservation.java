package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a location observation to be pushed to the Kernel resource tracker.
 * Maps to the Kernel {@code POST /api/resources/{resourceId}/location-observations} body.
 *
 * @param resourceId  the Kernel resource identifier linked to the Yeofencer object/device
 * @param latitude    WGS-84 latitude
 * @param longitude   WGS-84 longitude
 * @param altitude    altitude in metres (optional, may be null)
 * @param accuracy    GPS horizontal accuracy in metres (optional)
 * @param speed       speed in m/s (optional)
 * @param heading     heading in degrees 0-360 (optional)
 * @param observedAt  timestamp of the measurement; defaults to now if null
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public record KernelLocationObservation(
        UUID resourceId,
        double latitude,
        double longitude,
        Double altitude,
        Double accuracy,
        Double speed,
        Double heading,
        Instant observedAt
) {}
