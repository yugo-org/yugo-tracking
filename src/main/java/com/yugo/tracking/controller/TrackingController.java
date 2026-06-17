package com.yugo.tracking.controller;

import com.yugo.tracking.dto.SegmentBaselineResponse;
import com.yugo.tracking.dto.SegmentStatsResponse;
import com.yugo.tracking.model.BusAssignment;
import com.yugo.tracking.model.TrackingPosition;
import com.yugo.tracking.repository.BusAssignmentRepository;
import com.yugo.tracking.repository.TrackingPositionRepository;
import com.yugo.tracking.service.BaselineAggregationService;
import com.yugo.tracking.service.SegmentDetectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tracking")
@RequiredArgsConstructor
@Slf4j
public class TrackingController {

    private final BaselineAggregationService aggregationService;
    private final TrackingPositionRepository positionRepo;
    private final BusAssignmentRepository assignmentRepo;
    private final SegmentDetectionService segmentDetector;

    /**
     * Tier 1 ETA — called by yugo-routing every journey request.
     * Returns average speed/duration for a segment in the last N minutes.
     */
    @GetMapping("/segment/stats")
    public ResponseEntity<SegmentStatsResponse> getSegmentStats(
            @RequestParam UUID routeId,
            @RequestParam UUID fromStopId,
            @RequestParam UUID toStopId,
            @RequestParam(defaultValue = "30") int lastMinutes) {

        return aggregationService.getLiveStats(routeId, fromStopId, toStopId, lastMinutes)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    /**
     * Tier 2 baselines — called by yugo-routing's scheduled refresh every 10 min.
     * Returns all segment averages grouped by hour/day with enough samples.
     */
    @GetMapping("/segment/baselines")
    public List<SegmentBaselineResponse> getBaselines() {
        return aggregationService.computeBaselines();
    }

    /**
     * Recent positions for a route — passenger app map view.
     * Returns last known position of each bus on the route.
     */
    @GetMapping("/buses/{routeId}/positions")
    public List<TrackingPosition> getBusPositions(@PathVariable UUID routeId) {
        return positionRepo.findLatestPositionsByRoute(routeId,
                Instant.now().minus(10, ChronoUnit.MINUTES));
    }

    /** Admin: assign a bus to a route */
    @PostMapping("/admin/buses/{busId}/assign")
    public ResponseEntity<Void> assignBus(
            @PathVariable String busId,
            @RequestParam UUID routeId,
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        assignmentRepo.deactivateAll(busId);
        assignmentRepo.save(BusAssignment.builder()
                .busId(busId).routeId(routeId).active(true).build());
        segmentDetector.clearStopCache(); // force reload for new route
        return ResponseEntity.ok().build();
    }

    /** Admin: clear segment detection state for a bus (e.g., after service break) */
    @DeleteMapping("/admin/buses/{busId}/state")
    public ResponseEntity<Void> clearBusState(
            @PathVariable String busId,
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        segmentDetector.clearStateForBus(busId);
        return ResponseEntity.ok().build();
    }
}