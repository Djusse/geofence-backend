-- V21: Device Manager — kind of device attached to a monitored object.
--
-- Decision A5/A8 of the mobile QR plan: a device is either the Geofence mobile
-- app (`mobile_app`, paired with a QR code) or a dedicated hardware probe
-- (`hardware_sensor`, paired by physical provisioning, never with a QR code).
--
-- Decision A7 ("clean base") applies: existing rows get the only kind the
-- platform produced so far, i.e. the mobile app.

ALTER TABLE devices
    ADD COLUMN IF NOT EXISTS device_type VARCHAR(32) NOT NULL DEFAULT 'mobile_app';

-- Guard against typos and future kinds that were not introduced deliberately.
ALTER TABLE devices
    DROP CONSTRAINT IF EXISTS ck_devices_device_type;

ALTER TABLE devices
    ADD CONSTRAINT ck_devices_device_type
        CHECK (device_type IN ('mobile_app', 'hardware_sensor'));

-- Decision A6: one object carries exactly one and only one device.
CREATE UNIQUE INDEX IF NOT EXISTS uq_devices_one_per_object ON devices (object_id);
