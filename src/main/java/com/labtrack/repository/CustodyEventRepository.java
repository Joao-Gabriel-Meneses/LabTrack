package com.labtrack.repository;

import com.labtrack.domain.CustodyEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CustodyEventRepository extends JpaRepository<CustodyEvent, Long> {
    List<CustodyEvent> findBySampleIdOrderBySeqAsc(Long sampleId);

    Optional<CustodyEvent> findTopBySampleIdOrderBySeqDesc(Long sampleId);

    Optional<CustodyEvent> findTopBySampleIdAndTemperatureCIsNotNullOrderBySeqDesc(Long sampleId);

    @Query("select e from CustodyEvent e join fetch e.sample s join fetch s.laboratory "
         + "where s.id in :ids order by s.id, e.seq")
    List<CustodyEvent> findAllWithSampleBySampleIdIn(@Param("ids") Collection<Long> ids);

    @Query("select distinct e.sample.id from CustodyEvent e where e.action = :action")
    List<Long> findSampleIdsWithAction(@Param("action") String action);
}
