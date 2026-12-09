package com.labtrack.repository;

import com.labtrack.domain.BarcodeRestriction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface BarcodeRestrictionRepository extends JpaRepository<BarcodeRestriction, Long> {
    List<BarcodeRestriction> findBySampleIdIn(Collection<Long> sampleIds);
}
