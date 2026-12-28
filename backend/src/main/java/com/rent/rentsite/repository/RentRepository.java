package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.enums.RentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RentRepository extends JpaRepository<Rent, Long> {
    Page<Rent> findByFlatId(Long flatId, Pageable pageable);

    Page<Rent> findByTenantId(Long tenantId, Pageable pageable);

    Page<Rent> findByContractId(Long contractId, Pageable pageable);

    Page<Rent> findByStatus(RentStatus status, Pageable pageable);

    boolean existsByFlatIdAndStatus(Long flatId, RentStatus status);
    boolean existsByFlatIdAndTenantIdAndStatus(
        Long flatId,
        Long tenantId,
        RentStatus status
    );
}
