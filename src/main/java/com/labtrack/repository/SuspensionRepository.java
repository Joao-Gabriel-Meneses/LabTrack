package com.labtrack.repository;

import com.labtrack.domain.Suspension;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SuspensionRepository extends JpaRepository<Suspension, Long> {
    List<Suspension> findBySampleIdIn(Collection<Long> sampleIds);
}
