package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Request;
import com.rent.rentsite.entity.enums.RequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestRepository extends JpaRepository<Request, Long> {

    Page<Request> findByFlatId(Long flatId, Pageable pageable);

    Page<Request> findByTenantId(Long tenantId, Pageable pageable);

    Page<Request> findByStatus(RequestStatus status, Pageable pageable);
}