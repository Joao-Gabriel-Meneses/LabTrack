package com.labtrack.repository;

import com.labtrack.domain.RunSlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RunSlotRepository extends JpaRepository<RunSlot, Long> {
    boolean existsBySampleId(Long sampleId);

    Optional<RunSlot> findBySampleId(Long sampleId);

    long countByRunId(Long runId);

    List<RunSlot> findByRunIdOrderByWellIndexAsc(Long runId);
}
