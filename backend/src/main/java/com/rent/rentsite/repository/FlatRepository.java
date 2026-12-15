package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Flat;
import com.rent.rentsite.entity.enums.FlatStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlatRepository extends JpaRepository<Flat, Long> {

    Page<Flat> findByLandlordId(Long landlordId, Pageable pageable);

    Page<Flat> findByStatus(FlatStatus status, Pageable pageable);

    Page<Flat> findByLandlordIdAndStatus(Long landlordId, FlatStatus status, Pageable pageable);
}