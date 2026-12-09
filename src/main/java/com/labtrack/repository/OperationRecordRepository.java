package com.labtrack.repository;

import com.labtrack.domain.OperationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OperationRecordRepository extends JpaRepository<OperationRecord, Long> {
    Optional<OperationRecord> findByOperationId(String operationId);
}
