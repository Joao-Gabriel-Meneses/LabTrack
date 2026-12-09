package com.labtrack.repository;

import com.labtrack.domain.Barcode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BarcodeRepository extends JpaRepository<Barcode, Long> {
    List<Barcode> findAllByOrderByPositionAsc();

    Optional<Barcode> findByCode(String code);
}
