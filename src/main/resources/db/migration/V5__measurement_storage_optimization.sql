-- =============================================================================
-- V5: optimized measurement storage
--   numeric_parameters.storage_precision  -> min delta to persist a new reading
--   parameter_measurements.occurrence_count -> STRING duplicate aggregation
-- =============================================================================

ALTER TABLE numeric_parameters
    ADD COLUMN storage_precision NUMERIC(38,6) NOT NULL DEFAULT 1;

ALTER TABLE parameter_measurements
    ADD COLUMN occurrence_count INTEGER NOT NULL DEFAULT 1;
