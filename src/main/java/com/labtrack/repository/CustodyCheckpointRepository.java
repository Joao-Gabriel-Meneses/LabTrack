package com.labtrack.repository;

import com.labtrack.domain.CustodyCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CustodyCheckpointRepository extends JpaRepository<CustodyCheckpoint, Long> {
    Optional<CustodyCheckpoint> findBySampleId(Long sampleId);

    List<CustodyCheckpoint> findBySampleIdIn(Collection<Long> sampleIds);
}
