package com.yugo.tracking.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class SegmentStatsResponse {
    private UUID routeId;
    private UUID fromStopId;
    private UUID toStopId;
    private double avgSpeedMps;
    private double avgDurationSec;
    private int sampleCount;
    private String freshestObservationAt; // ISO-8601
    private String confidence;            // "LIVE"
}
