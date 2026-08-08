package com.yugo.tracking.controller;

import com.yugo.tracking.dto.BusPositionDto;
import com.yugo.tracking.dto.FleetStatusDto;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tracking")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Tracking", description = "Bus position tracking, fleet status, and segment stats.")
public class TrackingController {

    private final BaselineAggregationService aggregationService;
    private final TrackingPositionRepository positionRepo;
    private final BusAssignmentRepository assignmentRepo;
    private final SegmentDetectionService segmentDetector;
    private final com.yugo.tracking.service.PositionService positionService;

    // ── Position ingest (operator app, HTTP alternative to MQTT) ──────────────

    @org.springframework.beans.factory.annotation.Value("${yugo.tracking.device-key:}")
    private String deviceKey;

    @PostMapping("/positions")
    @Operation(summary = "Report a live position",
               description = "A GPS device / on-route vehicle posts its position over HTTP. Feeds the same "
                       + "store as the MQTT ingest so the bus appears on live maps. busId = the vehicle id. "
                       + "Requires header X-Device-Key when a device key is configured.")
    public ResponseEntity<Void> reportPosition(
            @org.springframework.web.bind.annotation.RequestHeader(value = "X-Device-Key", required = false)
            String providedKey,
            @org.springframework.web.bind.annotation.RequestBody
            com.yugo.tracking.dto.MqttPositionPayload payload) {
        if (deviceKey != null && !deviceKey.isBlank() && !deviceKey.equals(providedKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (payload.getBusId() == null || payload.getBusId().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        if (payload.getTs() == null || payload.getTs().isBlank()) {
            payload.setTs(java.time.OffsetDateTime.now().toString());
        }
        positionService.handlePosition(payload);
        return ResponseEntity.accepted().build();
    }

    // ── GPS device management (list + assign device -> vehicle/route) ──────────

    @GetMapping("/devices")
    @Operation(summary = "List GPS devices",
               description = "Each tracking device (busId) with its vehicle/route link, active flag and last-seen.",
               security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER')")
    public List<com.yugo.tracking.dto.DeviceDto> listDevices() {
        Instant onlineSince = Instant.now().minus(2, ChronoUnit.MINUTES);
        return assignmentRepo.findAll().stream().map(a -> toDeviceDto(a, onlineSince)).toList();
    }

    @PostMapping("/devices")
    @Operation(summary = "Register a GPS device", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER')")
    public ResponseEntity<com.yugo.tracking.dto.DeviceDto> registerDevice(
            @RequestBody com.yugo.tracking.dto.DeviceUpsertRequest req) {
        if (req.busId() == null || req.busId().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        BusAssignment a = assignmentRepo.findById(req.busId()).orElseGet(BusAssignment::new);
        a.setBusId(req.busId());
        if (req.routeId() != null) a.setRouteId(req.routeId());
        if (req.vehicleId() != null) a.setVehicleId(req.vehicleId());
        if (req.deviceName() != null) a.setDeviceName(req.deviceName());
        a.setActive(req.active() == null || req.active());
        BusAssignment saved = assignmentRepo.save(a);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toDeviceDto(saved, Instant.now().minus(2, ChronoUnit.MINUTES)));
    }

    @PatchMapping("/devices/{busId}")
    @Operation(summary = "Update / assign a GPS device", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER')")
    public ResponseEntity<com.yugo.tracking.dto.DeviceDto> updateDevice(
            @PathVariable String busId,
            @RequestBody com.yugo.tracking.dto.DeviceUpsertRequest req) {
        BusAssignment a = assignmentRepo.findById(busId).orElse(null);
        if (a == null) return ResponseEntity.notFound().build();
        // Callers send full state, so a null field here means "clear it", not "leave it".
        a.setVehicleId(req.vehicleId());
        a.setDeviceName(req.deviceName());
        a.setRouteId(req.routeId());
        if (req.active() != null) a.setActive(req.active());
        BusAssignment saved = assignmentRepo.save(a);
        return ResponseEntity.ok(toDeviceDto(saved, Instant.now().minus(2, ChronoUnit.MINUTES)));
    }

    @GetMapping("/devices/{busId}")
    @Operation(summary = "Get one GPS device", security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER')")
    public ResponseEntity<com.yugo.tracking.dto.DeviceDto> getDevice(@PathVariable String busId) {
        return assignmentRepo.findById(busId)
                .map(a -> ResponseEntity.ok(toDeviceDto(a, Instant.now().minus(2, ChronoUnit.MINUTES))))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/devices/{busId}/positions")
    @Operation(summary = "Position history for a device",
               description = "Every position this device has reported, newest first, paginated.",
               security = @SecurityRequirement(name = "bearerAuth"))
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER')")
    public org.springframework.data.domain.Page<com.yugo.tracking.dto.DevicePositionDto> getDevicePositions(
            @PathVariable String busId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        var pageable = org.springframework.data.domain.PageRequest.of(page, Math.min(size, 200));
        return positionRepo.findByBusIdOrderByObservedAtDesc(busId, pageable)
                .map(p -> com.yugo.tracking.dto.DevicePositionDto.builder()
                        .id(p.getId())
                        .observedAt(p.getObservedAt())
                        .lat(p.getLocation().getY())
                        .lon(p.getLocation().getX())
                        .speedMps(p.getSpeedMps())
                        .headingDeg(p.getHeadingDeg())
                        .hdop(p.getHdop())
                        .satellites(p.getSatellites())
                        .stale(p.isStale())
                        .build());
    }

    private com.yugo.tracking.dto.DeviceDto toDeviceDto(BusAssignment a, Instant onlineSince) {
        Instant lastSeen = positionRepo.findLatestByBusId(a.getBusId())
                .map(TrackingPosition::getObservedAt).orElse(null);
        boolean online = lastSeen != null && lastSeen.isAfter(onlineSince);
        return com.yugo.tracking.dto.DeviceDto.builder()
                .busId(a.getBusId())
                .deviceName(a.getDeviceName())
                .routeId(a.getRouteId())
                .vehicleId(a.getVehicleId())
                .active(a.isActive())
                .lastSeenAt(lastSeen)
                .online(online)
                .build();
    }

    // ── Public read endpoints ─────────────────────────────────────────────────

    @GetMapping("/buses/{routeId}/positions")
    @Operation(summary = "Bus positions on route",
               description = "Last known position of each bus on a route in the past 10 minutes. Public.")
    public List<BusPositionDto> getBusPositionsByRoute(@PathVariable UUID routeId) {
        Instant freshSince = Instant.now().minus(10, ChronoUnit.MINUTES);
        return positionRepo.findLatestPositionsByRoute(routeId, freshSince)
                .stream().map(this::toPositionDto).toList();
    }

    @GetMapping("/buses/{busId}/position")
    @Operation(summary = "Position of a specific bus",
               description = "Last known GPS position for a bus by its ID. Returns 204 if no recent data.")
    public ResponseEntity<BusPositionDto> getBusPosition(@PathVariable String busId) {
        return positionRepo.findLatestByBusId(busId)
                .map(p -> ResponseEntity.ok(toPositionDto(p)))
                .orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/vehicles/{vehicleId}/position")
    @Operation(summary = "Position of the device on a vehicle",
               description = "Last known GPS position for the tracker mounted on a fleet vehicle. "
                           + "Operators know their vehicle, not which tracker is bolted to it, so "
                           + "this resolves the device for them. Returns 204 if no device or no fix.")
    public ResponseEntity<BusPositionDto> getVehiclePosition(@PathVariable UUID vehicleId) {
        // More than one device can be linked to a vehicle, so answer with the freshest fix
        // among them rather than failing on the ambiguity.
        return assignmentRepo.findActiveByVehicleId(vehicleId).stream()
                .map(a -> positionRepo.findLatestByBusId(a.getBusId()))
                .flatMap(java.util.Optional::stream)
                .max(java.util.Comparator.comparing(TrackingPosition::getObservedAt))
                .map(p -> ResponseEntity.ok(toPositionDto(p)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    // ── Fleet management (ADMIN / ORG_OWNER) ─────────────────────────────────

    @GetMapping("/buses")
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER','ORG_MANAGER')")
    @Operation(summary = "Fleet status",
               description = "All active buses with last known position and online/offline status.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public List<FleetStatusDto> getFleetStatus() {
        return activeFleet();
    }

    @GetMapping("/positions")
    @Operation(summary = "All live bus positions",
               description = "Latest position + online status of every active bus. Available to any "
                       + "authenticated user for live maps (passenger + admin).",
               security = @SecurityRequirement(name = "bearerAuth"))
    public List<FleetStatusDto> getAllPositions() {
        return activeFleet();
    }

    private List<FleetStatusDto> activeFleet() {
        Instant freshSince = Instant.now().minus(10, ChronoUnit.MINUTES);
        return assignmentRepo.findAllActive().stream().map(bus -> {
            var pos = positionRepo.findLatestByBusId(bus.getBusId());
            return FleetStatusDto.builder()
                    .busId(bus.getBusId())
                    .routeId(bus.getRouteId())
                    .assignedAt(bus.getAssignedAt())
                    .lat(pos.map(p -> p.getLocation() != null ? p.getLocation().getY() : null).orElse(null))
                    .lon(pos.map(p -> p.getLocation() != null ? p.getLocation().getX() : null).orElse(null))
                    .lastSeen(pos.map(TrackingPosition::getObservedAt).orElse(null))
                    .online(pos.map(p -> p.getObservedAt().isAfter(freshSince)).orElse(false))
                    .build();
        }).toList();
    }

    @PostMapping("/buses/{busId}/assign")
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER')")
    @Operation(summary = "Assign bus to route",
               description = "Links a bus to a route so its GPS positions are tracked under that route.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> assignBus(@PathVariable String busId, @RequestParam UUID routeId) {
        assignmentRepo.deactivateAll(busId);
        assignmentRepo.save(BusAssignment.builder().busId(busId).routeId(routeId).active(true).build());
        segmentDetector.clearStopCache();
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/buses/{busId}/state")
    @PreAuthorize("hasAnyRole('ADMIN','ORG_OWNER')")
    @Operation(summary = "Clear bus tracking state",
               description = "Resets segment detection state for a bus — use after a break or route change.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> clearBusState(@PathVariable String busId) {
        segmentDetector.clearStateForBus(busId);
        return ResponseEntity.ok().build();
    }

    // ── Internal (used by yugo-routing) ──────────────────────────────────────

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

    @GetMapping("/segment/baselines")
    @Operation(hidden = true)
    public List<SegmentBaselineResponse> getBaselines() {
        return aggregationService.computeBaselines();
    }

    private BusPositionDto toPositionDto(TrackingPosition p) {
        return BusPositionDto.builder()
                .busId(p.getBusId())
                .lat(p.getLocation() != null ? p.getLocation().getY() : null)
                .lon(p.getLocation() != null ? p.getLocation().getX() : null)
                .observedAt(p.getObservedAt())
                .build();
    }
}
