package com.rent.rentsite.repository;

import com.rent.rentsite.entity.FlatMedia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlatMediaRepository extends JpaRepository<FlatMedia, Long> {

    Page<FlatMedia> findByFlat_FlatId(Long flatId, Pageable pageable);
}