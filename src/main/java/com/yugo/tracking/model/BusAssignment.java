package com.yugo.tracking.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bus_assignments", schema = "yugo_tracking")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BusAssignment {

    @Id
    @Column(name = "bus_id")
    private String busId;

    /** The route this device currently serves. Null until someone assigns one. */
    @Column(name = "route_id")
    private UUID routeId;

    /** The fleet vehicle this GPS device is mounted on (1:1), if assigned. */
    @Column(name = "vehicle_id")
    private UUID vehicleId;

    /** Human-friendly device label. */
    @Column(name = "device_name")
    private String deviceName;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "active")
    private boolean active;

    @PrePersist
    public void prePersist() {
        if (assignedAt == null) assignedAt = Instant.now();
    }
}