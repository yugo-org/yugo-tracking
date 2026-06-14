package com.yugo.tracking.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class LivePositionMessage {
    private String busId;
    private UUID routeId;
    private double lat;
    private double lon;
    private double speedMps;
    private int headingDeg;
    private String observedAt;
    private boolean stale;
}
