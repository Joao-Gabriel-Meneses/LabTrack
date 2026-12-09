package com.labtrack.repository;

import com.labtrack.domain.Reagent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReagentRepository extends JpaRepository<Reagent, Long> {
    Optional<Reagent> findByCode(String code);

    List<Reagent> findByCodeIn(Collection<String> codes);
}
