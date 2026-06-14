package com.yugo.tracking.service;

import com.yugo.tracking.dto.LivePositionMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BroadcastService {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Sends a position update to all passenger app clients
     * subscribed to /topic/positions/{routeId}.
     */
    public void broadcast(UUID routeId, LivePositionMessage message) {
        messagingTemplate.convertAndSend("/topic/positions/" + routeId, message);
    }
}
