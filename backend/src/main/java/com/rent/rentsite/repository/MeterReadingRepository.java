package com.rent.rentsite.repository;

import com.rent.rentsite.entity.MeterReading;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {

    Page<MeterReading> findByMeterId(Long meterId, Pageable pageable);
}