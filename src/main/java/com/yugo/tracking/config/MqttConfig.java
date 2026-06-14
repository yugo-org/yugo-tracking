package com.yugo.tracking.config;

import com.yugo.tracking.mqtt.MqttSubscriber;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
@RequiredArgsConstructor
public class MqttConfig {

    private final TrackingProperties props;
    private final MqttSubscriber mqttSubscriber;

    @Bean
    public MqttClient mqttClient() throws MqttException {
        MqttClient client = new MqttClient(
                props.getMqtt().getBrokerUrl(),
                props.getMqtt().getClientId(),
                new MemoryPersistence()
        );

        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(false);          // persistent session — broker queues while offline
        options.setAutomaticReconnect(true);
        options.setKeepAliveInterval(30);
        if (!props.getMqtt().getUsername().isBlank()) {
            options.setUserName(props.getMqtt().getUsername());
            options.setPassword(props.getMqtt().getPassword().toCharArray());
        }

        client.setCallback(mqttSubscriber);
        client.connect(options);

        client.subscribe(props.getMqtt().getTopicPosition(), props.getMqtt().getQos());
        client.subscribe(props.getMqtt().getTopicHealth(),   props.getMqtt().getQos());

        log.info("MQTT connected to {} and subscribed to position + health topics",
                props.getMqtt().getBrokerUrl());
        return client;
    }
}
