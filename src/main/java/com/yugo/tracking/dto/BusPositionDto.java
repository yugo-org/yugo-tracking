package com.yugo.tracking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BusPositionDto {
    private String busId;
    private Double lat;
    private Double lon;
    private Instant observedAt;
}
