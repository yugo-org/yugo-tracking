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

    @Column(name = "route_id", nullable = false)
    private UUID routeId;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "active")
    private boolean active;

    @PrePersist
    public void prePersist() {
        if (assignedAt == null) assignedAt = Instant.now();
    }
}