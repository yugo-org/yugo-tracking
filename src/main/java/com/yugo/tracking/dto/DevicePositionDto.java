package com.yugo.tracking.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

/** One recorded position report from a device, as shown in its history list. */
@Builder
public record DevicePositionDto(
        Long id,
        Instant observedAt,
        double lat,
        double lon,
        BigDecimal speedMps,
        Integer headingDeg,
        BigDecimal hdop,
        Integer satellites,
        boolean stale
) {}
