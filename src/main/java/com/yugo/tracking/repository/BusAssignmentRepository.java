package com.yugo.tracking.repository;

import com.yugo.tracking.model.BusAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface BusAssignmentRepository extends JpaRepository<BusAssignment, String> {

    @Query("SELECT a FROM BusAssignment a WHERE a.busId = :busId AND a.active = true")
    Optional<BusAssignment> findActiveBus(@Param("busId") String busId);

    @Modifying
    @Transactional
    @Query("UPDATE BusAssignment a SET a.active = false WHERE a.busId = :busId")
    void deactivateAll(@Param("busId") String busId);

    @Query("SELECT a FROM BusAssignment a WHERE a.active = true")
    java.util.List<BusAssignment> findAllActive();
}