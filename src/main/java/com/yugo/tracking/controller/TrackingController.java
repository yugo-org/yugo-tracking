package com.yugo.tracking.controller;

import com.yugo.tracking.dto.SegmentBaselineResponse;
import com.yugo.tracking.dto.SegmentStatsResponse;
import com.yugo.tracking.model.BusAssignment;
import com.yugo.tracking.model.TrackingPosition;
import com.yugo.tracking.repository.BusAssignmentRepository;
import com.yugo.tracking.repository.TrackingPositionRepository;
import com.yugo.tracking.service.BaselineAggregationService;
import com.yugo.tracking.service.SegmentDetectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Tracking", description = "Bus position tracking. Public read endpoints and admin bus assignment.")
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
    @Operation(hidden = true)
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
    @Operation(hidden = true)
    public List<SegmentBaselineResponse> getBaselines() {
        return aggregationService.computeBaselines();
    }

    /**
     * Recent positions for a route — passenger app map view.
     * Returns last known position of each bus on the route.
     */
    @GetMapping("/buses/{routeId}/positions")
    @Operation(summary = "Get bus positions on route", description = "Returns last known position of each bus on a route in the past 10 minutes. Public.")
    public List<TrackingPosition> getBusPositions(@PathVariable UUID routeId) {
        return positionRepo.findLatestPositionsByRoute(routeId,
                Instant.now().minus(10, ChronoUnit.MINUTES));
    }

    @PostMapping("/admin/buses/{busId}/assign")
    @Operation(summary = "Assign bus to route", description = "Links a bus to a route so its GPS positions are tracked under that route. ADMIN only.", security = @SecurityRequirement(name = "bearerAuth"))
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

    @GetMapping("/admin/buses")
    @Operation(summary = "Fleet status", description = "Returns all active buses with their last known position and staleness. ADMIN only.", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<java.util.Map<String, Object>>> getFleetStatus(
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        List<BusAssignment> active = assignmentRepo.findAllActive();
        Instant freshSince = Instant.now().minus(10, ChronoUnit.MINUTES);

        List<java.util.Map<String, Object>> fleet = active.stream().map(bus -> {
            var pos = positionRepo.findLatestByBusId(bus.getBusId());
            java.util.Map<String, Object> entry = new java.util.LinkedHashMap<>();
            entry.put("busId", bus.getBusId());
            entry.put("routeId", bus.getRouteId());
            entry.put("assignedAt", bus.getAssignedAt());
            pos.ifPresentOrElse(p -> {
                entry.put("lat", p.getLocation() != null ? p.getLocation().getY() : null);
                entry.put("lon", p.getLocation() != null ? p.getLocation().getX() : null);
                entry.put("lastSeen", p.getObservedAt());
                entry.put("online", p.getObservedAt().isAfter(freshSince));
            }, () -> {
                entry.put("lastSeen", null);
                entry.put("online", false);
            });
            return entry;
        }).toList();

        return ResponseEntity.ok(fleet);
    }

    @DeleteMapping("/admin/buses/{busId}/state")
    @Operation(summary = "Clear bus tracking state", description = "Resets segment detection state for a bus — use after a break or route change. ADMIN only.", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> clearBusState(
            @PathVariable String busId,
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        segmentDetector.clearStateForBus(busId);
        return ResponseEntity.ok().build();
    }
}