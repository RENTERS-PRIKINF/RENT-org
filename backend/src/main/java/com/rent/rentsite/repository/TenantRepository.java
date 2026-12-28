package com.rent.rentsite.repository;

import com.rent.rentsite.entity.Tenant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
    Page<Tenant> findByUserId(Long userId, Pageable pageable);

    Optional<Tenant> findByUserId(Long userId);
}
