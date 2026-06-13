package com.yugo.tracking.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tracking_segment_observations", schema = "yugo_tracking")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SegmentObservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String busId;
    private UUID routeId;
    private UUID fromStopId;
    private UUID toStopId;
    private Instant departedAt;
    private Instant arrivedAt;
    private int durationSec;
    private BigDecimal avgSpeedMps;
}
