package com.yugo.tracking.dto.feign;

import lombok.Data;

import java.util.UUID;

@Data
public class StopDetailDto {
    private UUID stopId;
    private String stopName;
    private double lat;
    private double lon;
}
