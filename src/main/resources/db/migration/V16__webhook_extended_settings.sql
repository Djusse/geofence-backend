-- Add extended webhook delivery settings to the platforms table.
-- Columns are nullable to stay compatible with existing rows; the application
-- layer falls back to sensible defaults (3 attempts, email alert enabled) when
-- the value is NULL (i.e. for rows created before this migration).

ALTER TABLE platforms
    ADD COLUMN IF NOT EXISTS webhook_max_attempts INTEGER,
    ADD COLUMN IF NOT EXISTS webhook_email_alert   BOOLEAN;
