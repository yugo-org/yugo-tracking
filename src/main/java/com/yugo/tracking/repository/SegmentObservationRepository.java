package com.yugo.tracking.repository;

import com.yugo.tracking.dto.SegmentBaselineResponse;
import com.yugo.tracking.model.SegmentObservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SegmentObservationRepository extends JpaRepository<SegmentObservation, Long> {

    // Tier 1: recent observations for a specific segment
    @Query("""
        SELECT o FROM SegmentObservation o
        WHERE o.routeId = :routeId
          AND o.fromStopId = :fromStopId
          AND o.toStopId = :toStopId
          AND o.arrivedAt >= :since
        ORDER BY o.arrivedAt DESC
        """)
    List<SegmentObservation> findRecentBySegment(
            UUID routeId, UUID fromStopId, UUID toStopId, Instant since);

    // Tier 2: aggregate grouped by route/from/to/hour/day with minimum sample count
    @Query(value = """
        SELECT
            route_id       AS routeId,
            from_stop_id   AS fromStopId,
            to_stop_id     AS toStopId,
            EXTRACT(HOUR FROM arrived_at AT TIME ZONE 'Asia/Kathmandu')::INT AS hourOfDay,
            EXTRACT(DOW  FROM arrived_at AT TIME ZONE 'Asia/Kathmandu')::INT AS dayOfWeek,
            AVG(duration_sec)                AS meanDurationSec,
            STDDEV(duration_sec)             AS stddevDurationSec,
            COUNT(*)                         AS sampleCount
        FROM yugo_tracking.tracking_segment_observations
        GROUP BY route_id, from_stop_id, to_stop_id, hourOfDay, dayOfWeek
        HAVING COUNT(*) >= :minSamples
        """, nativeQuery = true)
    List<SegmentBaselineResponse> aggregateBySegmentHourDay(int minSamples);
}
