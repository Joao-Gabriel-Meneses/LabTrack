package com.labtrack.repository;

import com.labtrack.domain.ReagentLot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReagentLotRepository extends JpaRepository<ReagentLot, Long> {
    Optional<ReagentLot> findByCode(String code);

    @Query("select distinct l from ReagentLot l join l.families f where f.code in :codes")
    List<ReagentLot> findServingAny(@Param("codes") Collection<String> reagentCodes);

    @Query("select distinct l.code from ReagentLot l join l.families f where f.code in :codes")
    List<String> findCodesServingAny(@Param("codes") Collection<String> reagentCodes);

    @Query("select distinct l from ReagentLot l left join fetch l.families where l.id in :ids")
    List<ReagentLot> findWithFamiliesByIdIn(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from ReagentLot l where l.code = :code")
    Optional<ReagentLot> lockByCode(@Param("code") String code);
}
