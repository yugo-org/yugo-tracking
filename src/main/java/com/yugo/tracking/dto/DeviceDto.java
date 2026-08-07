package com.yugo.tracking.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/** A GPS device (identified by its tracking busId) and what it's linked to. */
@Builder
public record DeviceDto(
        String busId,
        String deviceName,
        UUID routeId,
        UUID vehicleId,
        boolean active,
        Instant lastSeenAt,
        boolean online
) {}
