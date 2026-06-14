package com.yugo.tracking.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.locationtech.jts.geom.Point;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "tracking_positions", schema = "yugo_tracking")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrackingPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bus_id", nullable = false)
    private String busId;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    // PostGIS Point — use JTS Point from org.locationtech.jts
    @Column(name = "location", nullable = false, columnDefinition = "GEOMETRY(Point,4326)")
    private Point location;

    @Column(name = "speed_mps")
    private BigDecimal speedMps;

    @Column(name = "heading_deg")
    private Integer headingDeg;

    @Column(name = "hdop")
    private BigDecimal hdop;

    @Column(name = "satellites")
    private Integer satellites;

    @Column(name = "stale")
    private boolean stale = false;
}