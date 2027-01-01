package com.rent.rentsite.repository;

import com.rent.rentsite.entity.FlatMedia;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlatMediaRepository extends JpaRepository<FlatMedia, Long> {
    Page<FlatMedia> findByFlat_FlatId(Long flatId, Pageable pageable);

    Page<FlatMedia> findByFlat_FlatIdAndCreatedAtBetween(
        Long flatId,
        LocalDateTime startAt,
        LocalDateTime endAt,
        Pageable pageable
    );
}
