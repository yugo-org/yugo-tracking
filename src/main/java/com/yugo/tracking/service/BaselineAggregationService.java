package com.yugo.tracking.service;

import com.yugo.tracking.config.TrackingProperties;
import com.yugo.tracking.dto.SegmentBaselineResponse;
import com.yugo.tracking.dto.SegmentStatsResponse;
import com.yugo.tracking.model.SegmentObservation;
import com.yugo.tracking.repository.SegmentObservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class BaselineAggregationService {

    private final SegmentObservationRepository observationRepo;
    private final TrackingProperties props;

    /**
     * Returns aggregated segment averages grouped by route/from/to/hour/day.
     * Only includes buckets with >= minSamples observations.
     * Called by yugo-routing's EtaEstimatorService every 10 minutes.
     */
    public List<SegmentBaselineResponse> computeBaselines() {
        int minSamples = props.getBaseline().getMinSamples();
        return observationRepo.aggregateBySegmentHourDay(minSamples);
    }

    /**
     * Returns live stats for a specific segment in the last N minutes.
     * Called by yugo-routing's EtaEstimatorService for Tier 1 ETA.
     */
    public Optional<SegmentStatsResponse> getLiveStats(
            UUID routeId, UUID fromStopId, UUID toStopId, int lastMinutes) {

        Instant since = Instant.now().minus(lastMinutes, ChronoUnit.MINUTES);
        List<SegmentObservation> recent = observationRepo
                .findRecentBySegment(routeId, fromStopId, toStopId, since);

        if (recent.isEmpty()) return Optional.empty();

        double avgDuration = recent.stream()
                .mapToInt(SegmentObservation::getDurationSec)
                .average()
                .orElse(0);
        double avgSpeed = recent.stream()
                .filter(o -> o.getAvgSpeedMps() != null)
                .mapToDouble(o -> o.getAvgSpeedMps().doubleValue())
                .average()
                .orElse(0);

        return Optional.of(SegmentStatsResponse.builder()
                .routeId(routeId)
                .fromStopId(fromStopId)
                .toStopId(toStopId)
                .avgSpeedMps(avgSpeed)
                .avgDurationSec(avgDuration)
                .sampleCount(recent.size())
                .freshestObservationAt(recent.get(0).getArrivedAt().toString())
                .confidence("LIVE")
                .build());
    }
}