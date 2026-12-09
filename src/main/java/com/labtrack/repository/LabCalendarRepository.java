package com.labtrack.repository;

import com.labtrack.domain.LabCalendar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LabCalendarRepository extends JpaRepository<LabCalendar, Long> {
    @Query("select c from LabCalendar c join fetch c.laboratory")
    List<LabCalendar> findAllWithLab();

    Optional<LabCalendar> findByLaboratoryCode(String code);
}
