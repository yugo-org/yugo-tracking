-- A device is a physical tracker; the route it serves is a separate, changeable fact.
-- Requiring route_id meant a tracker could not be registered before someone decided
-- which route it would run, and it made "unassign this device" impossible to express.
ALTER TABLE yugo_tracking.bus_assignments
    ALTER COLUMN route_id DROP NOT NULL;
