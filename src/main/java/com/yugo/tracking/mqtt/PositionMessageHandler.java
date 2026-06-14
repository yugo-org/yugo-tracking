package com.yugo.tracking.mqtt;

import com.yugo.tracking.dto.MqttPositionPayload;
import com.yugo.tracking.service.PositionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class PositionMessageHandler {

    private final PositionService positionService;

    public void handle(MqttPositionPayload payload) {
        try {
            if (payload.getBusId() == null || payload.getBusId().isBlank()) {
                log.warn("Received position payload with missing busId — discarding");
                return;
            }
            if (payload.getTs() == null) {
                log.warn("Received position payload with missing timestamp for bus {} — discarding",
                        payload.getBusId());
                return;
            }
            positionService.handlePosition(payload);
        } catch (Exception e) {
            log.error("Failed to handle position message for bus {}: {}",
                    payload.getBusId(), e.getMessage(), e);
            // Never propagate — MQTT subscriber must not crash
        }
    }
}