package com.yugo.tracking.repository;

import com.yugo.tracking.model.TrackingPosition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface TrackingPositionRepository extends JpaRepository<TrackingPosition, Long> {

    // Latest positions for all buses on a route, within freshness window
    @Query("""
        SELECT p FROM TrackingPosition p
        WHERE p.busId IN (
            SELECT a.busId FROM BusAssignment a
            WHERE a.routeId = :routeId AND a.active = true
        )
        AND p.observedAt >= :since
        AND p.stale = false
        ORDER BY p.busId, p.observedAt DESC
        """)
    List<TrackingPosition> findLatestPositionsByRoute(
            @Param("routeId") UUID routeId,
            @Param("since") Instant since
    );

    // Most recent position for a specific bus
    @Query("""
        SELECT p FROM TrackingPosition p
        WHERE p.busId = :busId
        ORDER BY p.observedAt DESC
        LIMIT 1
        """)
    java.util.Optional<TrackingPosition> findLatestByBusId(@Param("busId") String busId);

    /** Position history for one device, newest first. */
    org.springframework.data.domain.Page<TrackingPosition> findByBusIdOrderByObservedAtDesc(
            String busId, org.springframework.data.domain.Pageable pageable);

    // Mark positions older than threshold as stale
    @Query("""
        UPDATE TrackingPosition p SET p.stale = true
        WHERE p.observedAt < :threshold AND p.stale = false
        """)
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    int markStalePositions(@Param("threshold") Instant threshold);
}