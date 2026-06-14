package com.yugo.tracking.service;

import com.yugo.tracking.client.RouteServiceClient;
import com.yugo.tracking.config.TrackingProperties;
import com.yugo.tracking.dto.feign.StopDetailDto;
import com.yugo.tracking.model.BusDwellState;
import com.yugo.tracking.model.SegmentObservation;
import com.yugo.tracking.model.TrackingPosition;
import com.yugo.tracking.repository.SegmentObservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class SegmentDetectionService {

    private final RouteServiceClient routeClient;
    private final SegmentObservationRepository observationRepo;
    private final TrackingProperties props;

    // In-memory state per busId — reset on service restart
    private final ConcurrentHashMap<String, BusDwellState> busStates = new ConcurrentHashMap<>();

    // Cache of stops per route — loaded on first use, refreshed on demand
    private final ConcurrentHashMap<UUID, List<StopDetailDto>> stopCache = new ConcurrentHashMap<>();

    public void onPosition(String busId, UUID routeId, TrackingPosition position) {
        BusDwellState state = busStates.computeIfAbsent(busId, k -> new BusDwellState());
        List<StopDetailDto> stops = getStopsForRoute(routeId);

        double busLat = position.getLocation().getY();
        double busLon = position.getLocation().getX();

        // Find stop within dwell radius
        Optional<StopDetailDto> nearbyStop = stops.stream()
                .filter(s -> haversineMeters(busLat, busLon, s.getLat(), s.getLon())
                        <= props.getDwell().getRadiusMeters())
                .findFirst();

        switch (state.getState()) {

            case IN_TRANSIT -> {
                if (nearbyStop.isPresent()) {
                    // Bus entered stop radius — start dwell timer
                    state.setState(BusDwellState.State.DWELLING);
                    state.setCurrentStopId(nearbyStop.get().getStopId());
                    state.setCurrentStopName(nearbyStop.get().getStopName());
                    state.setDwellStartedAt(position.getObservedAt());
                    log.debug("Bus {} entered stop {} radius", busId, nearbyStop.get().getStopName());
                }
            }

            case DWELLING -> {
                if (nearbyStop.isEmpty()) {
                    // Bus left stop radius — check if dwell was long enough
                    long dwellSeconds = Duration.between(
                            state.getDwellStartedAt(), position.getObservedAt()).getSeconds();

                    if (dwellSeconds >= props.getDwell().getMinDwellSeconds()) {
                        // Confirmed stop visit
                        log.info("Bus {} confirmed stop at {} ({}s dwell)",
                                busId, state.getCurrentStopName(), dwellSeconds);

                        // If we have a previous stop, record the segment
                        if (state.getLastDepartedStopId() != null) {
                            recordSegment(busId, routeId,
                                    state.getLastDepartedStopId(), state.getLastDepartedAt(),
                                    state.getCurrentStopId(), state.getDwellStartedAt(),
                                    position.getSpeedMps());
                        }

                        // This stop becomes the last departed stop
                        state.setLastDepartedStopId(state.getCurrentStopId());
                        state.setLastDepartedAt(position.getObservedAt());
                    }

                    // Back to transit regardless of dwell duration
                    state.setState(BusDwellState.State.IN_TRANSIT);
                    state.setCurrentStopId(null);
                    state.setDwellStartedAt(null);

                } else if (!nearbyStop.get().getStopId().equals(state.getCurrentStopId())) {
                    // Bus drifted to a different stop's radius without going IN_TRANSIT
                    // Update to the new stop
                    state.setCurrentStopId(nearbyStop.get().getStopId());
                    state.setCurrentStopName(nearbyStop.get().getStopName());
                    state.setDwellStartedAt(position.getObservedAt());
                }
            }
        }
    }

    private void recordSegment(String busId, UUID routeId,
                               UUID fromStopId, Instant departedAt,
                               UUID toStopId, Instant arrivedAt,
                               BigDecimal speedMps) {
        int durationSec = (int) Duration.between(departedAt, arrivedAt).getSeconds();
        if (durationSec <= 0 || durationSec > 7200) {
            log.warn("Implausible segment duration {}s for bus {} — discarding", durationSec, busId);
            return;
        }

        SegmentObservation obs = SegmentObservation.builder()
                .busId(busId)
                .routeId(routeId)
                .fromStopId(fromStopId)
                .toStopId(toStopId)
                .departedAt(departedAt)
                .arrivedAt(arrivedAt)
                .durationSec(durationSec)
                .avgSpeedMps(speedMps)
                .build();

        observationRepo.save(obs);
        log.info("Segment recorded: bus {} route {} {}→{} {}s", busId, routeId, fromStopId, toStopId, durationSec);
    }

    private List<StopDetailDto> getStopsForRoute(UUID routeId) {
        return stopCache.computeIfAbsent(routeId, id -> routeClient.getStopsForRoute(id));
    }

    /** Haversine distance in meters between two lat/lon points. */
    private double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon/2) * Math.sin(dLon/2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
    }

    /** Admin: reset in-memory state for one bus (e.g. after service break or route change). */
    public void clearStateForBus(String busId) { busStates.remove(busId); }

    /** Admin or scheduler can call this to reload stop cache after route changes. */
    public void clearStopCache() { stopCache.clear(); }
}
