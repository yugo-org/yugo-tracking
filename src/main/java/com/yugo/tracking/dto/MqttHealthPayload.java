package com.yugo.tracking.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MqttHealthPayload {
    private String schema;    // "yugo.tracking.health.v1"
    private String busId;
    private String ts;        // ISO-8601
    private int battMv;       // battery millivolts
    private int rssi;         // WiFi/cellular signal
    private boolean gpsLock;
    private int satellites;
    private String firmwareVersion;
}