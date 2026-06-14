package com.yugo.tracking.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yugo.tracking.dto.MqttHealthPayload;
import com.yugo.tracking.dto.MqttPositionPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@Slf4j
@RequiredArgsConstructor
public class MqttSubscriber implements MqttCallback {

    private final PositionMessageHandler positionHandler;
    private final HealthMessageHandler   healthHandler;
    private final ObjectMapper objectMapper;

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        try {
            String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
            if (topic.contains("/position")) {
                MqttPositionPayload pos = objectMapper.readValue(payload, MqttPositionPayload.class);
                positionHandler.handle(pos);
            } else if (topic.contains("/health")) {
                MqttHealthPayload health = objectMapper.readValue(payload, MqttHealthPayload.class);
                healthHandler.handle(health);
            }
        } catch (Exception e) {
            log.warn("Failed to process MQTT message on topic {}: {}", topic, e.getMessage());
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        log.warn("MQTT connection lost: {} — Paho will auto-reconnect", cause.getMessage());
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // Not used — tracking service only subscribes, never publishes
    }
}
