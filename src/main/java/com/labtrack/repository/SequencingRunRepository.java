package com.labtrack.repository;

import com.labtrack.domain.SequencingRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SequencingRunRepository extends JpaRepository<SequencingRun, Long> {
    Optional<SequencingRun> findByCode(String code);
}
