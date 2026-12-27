package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Payment;
import com.rent.rentsite.entity.enums.PaymentDirection;
import com.rent.rentsite.entity.enums.PaymentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {

    Page<Payment> findByRentId(Long rentId, Pageable pageable);

    Page<Payment> findByType(PaymentType type, Pageable pageable);

    Page<Payment> findByDirection(PaymentDirection direction, Pageable pageable);
}