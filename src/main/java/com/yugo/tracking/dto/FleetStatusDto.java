package com.yugo.tracking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FleetStatusDto {
    private String busId;
    private UUID routeId;
    private Instant assignedAt;
    private Double lat;
    private Double lon;
    private Instant lastSeen;
    private boolean online;
}
