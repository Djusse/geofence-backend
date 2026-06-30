package com.yowyob.geofence.domain.model;

/**
 * How an ingested reading was handled by a type-specific storage agent.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public enum StorageOutcome {
    /** A new row was inserted in the measurement history. */
    STORED,
    /** An existing STRING row had its occurrence_count incremented. */
    AGGREGATED,
    /** The reading was processed (rules, last_value) but not persisted in history. */
    SKIPPED_STORAGE
}
