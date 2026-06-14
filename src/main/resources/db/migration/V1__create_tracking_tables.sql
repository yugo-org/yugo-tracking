CREATE TABLE IF NOT EXISTS yugo_tracking.tracking_positions (
                                                                id           BIGSERIAL PRIMARY KEY,
                                                                bus_id       VARCHAR(20) NOT NULL,
    observed_at  TIMESTAMP WITH TIME ZONE NOT NULL,
                               location     GEOMETRY(Point, 4326) NOT NULL,
    speed_mps    NUMERIC(6,3),
    heading_deg  INT,
    hdop         NUMERIC(4,2),
    satellites   INT,
    stale        BOOLEAN DEFAULT FALSE,
    UNIQUE (bus_id, observed_at)
    );

CREATE INDEX IF NOT EXISTS idx_tracking_pos_bus_time
    ON yugo_tracking.tracking_positions(bus_id, observed_at DESC);

CREATE INDEX IF NOT EXISTS idx_tracking_pos_geom
    ON yugo_tracking.tracking_positions USING GIST(location);

CREATE TABLE IF NOT EXISTS yugo_tracking.bus_assignments (
                                                             bus_id       VARCHAR(20) PRIMARY KEY,
    route_id     UUID NOT NULL,
    assigned_at  TIMESTAMP WITH TIME ZONE DEFAULT now(),
    active       BOOLEAN DEFAULT TRUE
    );

CREATE TABLE IF NOT EXISTS yugo_tracking.tracking_segment_observations (
                                                                           id             BIGSERIAL PRIMARY KEY,
                                                                           bus_id         VARCHAR(20) NOT NULL,
    route_id       UUID NOT NULL,
    from_stop_id   UUID NOT NULL,
    to_stop_id     UUID NOT NULL,
    departed_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    arrived_at     TIMESTAMP WITH TIME ZONE NOT NULL,
                                 duration_sec   INT NOT NULL,
                                 avg_speed_mps  NUMERIC(6,3)
    );

CREATE INDEX IF NOT EXISTS idx_seg_obs_lookup
    ON yugo_tracking.tracking_segment_observations(
    route_id, from_stop_id, to_stop_id, arrived_at DESC
    );

CREATE INDEX IF NOT EXISTS idx_seg_obs_time
    ON yugo_tracking.tracking_segment_observations(arrived_at DESC);