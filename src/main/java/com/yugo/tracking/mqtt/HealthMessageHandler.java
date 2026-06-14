package com.yugo.tracking.mqtt;

import com.yugo.tracking.dto.MqttHealthPayload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class HealthMessageHandler {

    public void handle(MqttHealthPayload payload) {
        try {
            if (payload.getBusId() == null || payload.getBusId().isBlank()) {
                log.warn("Health payload missing busId — discarding");
                return;
            }
            log.info("Bus {} health — batt: {}mV, GPS lock: {}, satellites: {}, firmware: {}",
                    payload.getBusId(),
                    payload.getBattMv(),
                    payload.isGpsLock(),
                    payload.getSatellites(),
                    payload.getFirmwareVersion()
            );
            // Future: persist to bus_health_events table, alert on low battery
        } catch (Exception e) {
            log.error("Failed to handle health message for bus {}: {}",
                    payload.getBusId(), e.getMessage(), e);
        }
    }
}