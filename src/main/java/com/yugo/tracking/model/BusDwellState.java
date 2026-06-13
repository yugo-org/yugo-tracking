package com.yugo.tracking.model;

import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class BusDwellState {

    public enum State { IN_TRANSIT, DWELLING }

    private State state = State.IN_TRANSIT;

    // The stop we think the bus is currently at (if DWELLING)
    private UUID currentStopId;
    private String currentStopName;
    private Instant dwellStartedAt;

    // The last stop the bus departed from (used to record segment when arriving at next)
    private UUID lastDepartedStopId;
    private Instant lastDepartedAt;
}
