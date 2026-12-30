package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Request;
import com.rent.rentsite.entity.enums.RequestStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

public interface RequestRepository
    extends JpaRepository<Request, Long>, JpaSpecificationExecutor<Request>
{
    Page<Request> findByFlatId(Long flatId, Pageable pageable);

    Page<Request> findByTenantId(Long tenantId, Pageable pageable);

    Page<Request> findByStatus(RequestStatus status, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Request> findForUpdateByRequestId(Long requestId);
}
