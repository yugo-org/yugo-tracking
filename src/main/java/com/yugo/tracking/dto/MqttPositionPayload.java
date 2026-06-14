package com.yugo.tracking.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MqttPositionPayload {
    private String schema;   // "yugo.tracking.position.v1"
    private String busId;
    private String ts;       // ISO-8601 string
    private double lat;
    private double lon;
    private double speedMps;
    private double headingDeg;
    private double hdop;
    private int sats;
    private int battMv;
}