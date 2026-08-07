-- GPS device management: link a tracking bus_id (the device) to a fleet vehicle
-- and give it a human name. route_id already exists (busId -> route for live maps).
ALTER TABLE yugo_tracking.bus_assignments
    ADD COLUMN IF NOT EXISTS vehicle_id  UUID,
    ADD COLUMN IF NOT EXISTS device_name VARCHAR(80);
