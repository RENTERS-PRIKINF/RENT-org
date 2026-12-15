package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Meter;
import com.rent.rentsite.entity.enums.MeterType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeterRepository extends JpaRepository<Meter, Long> {

    Page<Meter> findByFlatId(Long flatId, Pageable pageable);

    Page<Meter> findByMeterType(MeterType meterType, Pageable pageable);
}