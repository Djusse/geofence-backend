-- Phone sensor chosen for a parameter. The API accepted it (like the unit, whose column exists since
-- V14) but never stored it: a renamed measure was then simulated by the phone instead of measured.
ALTER TABLE object_parameters ADD COLUMN IF NOT EXISTS mobile_sensor_id VARCHAR(50);
