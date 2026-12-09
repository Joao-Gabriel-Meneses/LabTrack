package com.labtrack.repository;

import com.labtrack.domain.ReagentReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReagentReservationRepository extends JpaRepository<ReagentReservation, Long> {
    @Query("select r from ReagentReservation r join fetch r.reagent join fetch r.lot where r.requestId = :requestId")
    List<ReagentReservation> findByRequestIdWithReagent(@Param("requestId") String requestId);

    boolean existsByRunCode(String runCode);

    @Query("select coalesce(sum(r.units), 0) from ReagentReservation r where r.lot.id = :lotId")
    long sumUnitsByLotId(@Param("lotId") Long lotId);
}
