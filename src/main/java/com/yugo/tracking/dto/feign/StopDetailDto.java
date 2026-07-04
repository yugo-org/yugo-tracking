package com.yugo.tracking.dto.feign;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.UUID;

@Data
public class StopDetailDto {
    private UUID stopId;
    private String stopName;
    // yugo-route's RouteStopResponse uses latitude/longitude — map them onto lat/lon.
    @JsonProperty("latitude")
    private double lat;
    @JsonProperty("longitude")
    private double lon;
}
