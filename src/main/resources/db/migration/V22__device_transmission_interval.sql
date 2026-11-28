-- L6.1: the transmission interval becomes a mandatory property of the device.
--
-- Rationale: the interval was previously an optional toggle on the QR card,
-- defaulting to off. A QR without interval let the mobile app silently keep its
-- local frequency, so the server-side intent was lost. The interval now lives
-- on the device itself, is required at creation time, and is always emitted in
-- the QR payload.
--
-- The default (30 s) only backfills pre-existing rows; new rows always carry an
-- explicit value supplied by the client.

ALTER TABLE devices
    ADD COLUMN IF NOT EXISTS transmission_interval_seconds INTEGER NOT NULL DEFAULT 30;

ALTER TABLE devices
    DROP CONSTRAINT IF EXISTS ck_devices_transmission_interval;

ALTER TABLE devices
    ADD CONSTRAINT ck_devices_transmission_interval
        CHECK (transmission_interval_seconds BETWEEN 5 AND 86400);

COMMENT ON COLUMN devices.transmission_interval_seconds IS
    'Interval between two measurement batches, in seconds (5..86400). Imposed on the mobile app through the QR payload.';
