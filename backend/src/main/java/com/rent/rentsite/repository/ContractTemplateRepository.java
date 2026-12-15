package com.rent.rentsite.repository;

import com.rent.rentsite.entity.ContractTemplate;
import com.rent.rentsite.entity.enums.DocType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractTemplateRepository extends JpaRepository<ContractTemplate, Long> {

    Page<ContractTemplate> findByType(DocType type, Pageable pageable);

    Page<ContractTemplate> findByOwnerId(Long ownerId, Pageable pageable);

    Page<ContractTemplate> findByTypeAndOwnerId(DocType type, Long ownerId, Pageable pageable);
}