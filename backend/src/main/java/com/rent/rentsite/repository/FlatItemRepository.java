package com.rent.rentsite.repository;

import com.rent.rentsite.entity.FlatItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlatItemRepository extends JpaRepository<FlatItem, Long> {
    Page<FlatItem> findByFlatId(Long flatId, Pageable pageable);
}
