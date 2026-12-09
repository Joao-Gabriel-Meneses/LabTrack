package com.labtrack.repository;

import com.labtrack.domain.Holiday;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface HolidayRepository extends JpaRepository<Holiday, Long> {
    @Query("select h from Holiday h left join fetch h.laboratory")
    List<Holiday> findAllWithLab();
}
