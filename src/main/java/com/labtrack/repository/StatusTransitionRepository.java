package com.labtrack.repository;

import com.labtrack.domain.SampleStatus;
import com.labtrack.domain.StatusTransition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StatusTransitionRepository extends JpaRepository<StatusTransition, Long> {
    Optional<StatusTransition> findByFromStatusAndToStatus(SampleStatus from, SampleStatus to);
}
