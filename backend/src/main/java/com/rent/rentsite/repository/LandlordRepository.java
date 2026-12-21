package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Landlord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LandlordRepository extends JpaRepository<Landlord, Long> {
    
    Page<Landlord> findByUserId(Long userId, Pageable p);
}