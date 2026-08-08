package com.yugo.tracking.service;


import com.yugo.tracking.dto.LivePositionMessage;
import com.yugo.tracking.dto.MqttPositionPayload;
import com.yugo.tracking.model.BusAssignment;
import com.yugo.tracking.model.TrackingPosition;
import com.yugo.tracking.repository.BusAssignmentRepository;
import com.yugo.tracking.repository.TrackingPositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class PositionService {

    private final TrackingPositionRepository positionRepo;
    private final SegmentDetectionService    segmentDetector;
    private final BroadcastService           broadcaster;
    private final BusAssignmentRepository assignmentRepo;

    private final GeometryFactory geometryFactory =
            new GeometryFactory(new PrecisionModel(), 4326);

    public void handlePosition(MqttPositionPayload payload) {
        // Look up which route this bus is assigned to
        Optional<BusAssignment> assignment = assignmentRepo.findActiveBus(payload.getBusId());
        if (assignment.isEmpty()) {
            log.debug("No active route assignment for bus {} — skipping", payload.getBusId());
            return;
        }

        // A device may be registered before anyone decides which route it runs. Its
        // positions are still worth storing and showing on the map; only the
        // route-dependent work below has to be skipped.
        UUID routeId = assignment.get().getRouteId();
        Instant observedAt = Instant.parse(payload.getTs());
        Point location = geometryFactory.createPoint(
                new Coordinate(payload.getLon(), payload.getLat())
        );

        TrackingPosition position = TrackingPosition.builder()
                .busId(payload.getBusId())
                .observedAt(observedAt)
                .location(location)
                .speedMps(BigDecimal.valueOf(payload.getSpeedMps()))
                .headingDeg((int) payload.getHeadingDeg())
                .hdop(BigDecimal.valueOf(payload.getHdop()))
                .satellites(payload.getSats())
                .build();

        try {
            positionRepo.save(position);
        } catch (org.springframework.dao.DataIntegrityViolationException dup) {
            // (bus_id, observed_at) is unique. A device retrying after a timeout resends the
            // same fix, which is the same fact we already stored — accept it and move on
            // rather than failing an ingest the device cannot do anything about.
            log.debug("Duplicate position for bus {} at {} — already stored",
                    payload.getBusId(), observedAt);
            return;
        }

        if (routeId == null) {
            log.debug("Bus {} has no route assigned — stored position, skipping segment detection",
                    payload.getBusId());
            return;
        }

        // Segment detection is best-effort: a route-stops fetch failure (e.g. the bus is
        // assigned to a stale/removed route) must not fail the position ingest or block the
        // live-map broadcast. The raw position is already saved above.
        try {
            segmentDetector.onPosition(payload.getBusId(), routeId, position);
        } catch (Exception e) {
            log.warn("Segment detection skipped for bus {} route {}: {}",
                    payload.getBusId(), routeId, e.getMessage());
        }

        // Broadcast to WebSocket subscribers
        broadcaster.broadcast(routeId, LivePositionMessage.builder()
                .busId(payload.getBusId())
                .routeId(routeId)
                .lat(payload.getLat())
                .lon(payload.getLon())
                .speedMps(payload.getSpeedMps())
                .headingDeg((int) payload.getHeadingDeg())
                .observedAt(payload.getTs())
                .stale(false)
                .build());
    }
}
