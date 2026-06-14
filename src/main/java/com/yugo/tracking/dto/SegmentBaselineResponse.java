package com.yugo.tracking.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class SegmentBaselineResponse {
    private UUID routeId;
    private UUID fromStopId;
    private UUID toStopId;
    private int hourOfDay;
    private int dayOfWeek;
    private double meanDurationSec;
    private double stddevDurationSec;
    private int sampleCount;
}