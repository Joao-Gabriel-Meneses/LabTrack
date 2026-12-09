package com.labtrack.repository;

import com.labtrack.domain.Sample;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SampleRepository extends JpaRepository<Sample, Long> {
    Optional<Sample> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sample s where s.id = :id")
    Optional<Sample> lockById(@Param("id") Long id);

    @Query("select s from Sample s join fetch s.laboratory where s.id in :ids")
    List<Sample> findAllWithLabByIdIn(@Param("ids") Collection<Long> ids);
}
