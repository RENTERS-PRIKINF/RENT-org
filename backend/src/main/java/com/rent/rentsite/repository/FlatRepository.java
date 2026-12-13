package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Flat;
import com.rent.rentsite.entity.enums.FlatStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


public interface FlatRepository extends JpaRepository<Flat, Long> {
    
    List<Flat> findByStatus(FlatStatus status);
    
    List<Flat> findByLandlordId(Long landlordId);
}