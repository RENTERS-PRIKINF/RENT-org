package com.rent.rentsite.repository;

import com.rent.rentsite.entity.RequestMedia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestMediaRepository
    extends JpaRepository<RequestMedia, Long>
{
    Page<RequestMedia> findByRequestId(Long requestId, Pageable pageable);
}
