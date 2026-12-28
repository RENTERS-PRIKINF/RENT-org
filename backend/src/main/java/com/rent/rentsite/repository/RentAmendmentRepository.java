package com.rent.rentsite.repository;

import com.rent.rentsite.entity.RentAmendment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RentAmendmentRepository
    extends JpaRepository<RentAmendment, Long>
{
    Page<RentAmendment> findByRentId(Long rentId, Pageable pageable);

    Page<RentAmendment> findByContractId(Long contractId, Pageable pageable);

    boolean existsByRentId(Long rentId);
}
