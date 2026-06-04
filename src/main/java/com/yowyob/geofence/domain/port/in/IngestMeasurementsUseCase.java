package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.IngestionResult;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Input port for the ingestion agent: receives a device measurement batch keyed by
 * parameter name, stores the values and history, then triggers rule evaluation.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface IngestMeasurementsUseCase {

    /**
     * @param objectId   the internal object id the device reports for
     * @param values     map of parameter name -&gt; raw value (number, string, or {lat,lng}/GeoJSON)
     * @param recordedAt measurement time (defaults to now when null)
     */
    IngestionResult ingest(UUID objectId, Map<String, Object> values, Instant recordedAt);
}
