package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Payment;
import com.rent.rentsite.entity.enums.PaymentDirection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


public interface PaymentRepository extends JpaRepository<Payment, Long> {
    
    List<Payment> findByRentId(Long rentId);
    
    List<Payment> findByDirection(PaymentDirection direction);
}