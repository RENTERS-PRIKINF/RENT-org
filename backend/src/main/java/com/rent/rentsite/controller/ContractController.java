package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Contract;
import com.rent.rentsite.entity.enums.DocType;
import com.rent.rentsite.repository.ContractRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/contracts")
public class ContractController {

    private final ContractRepository repo;

    public ContractController(ContractRepository repo) {
        this.repo = repo;
    }

    public record ContractCreate(
            @NotBlank @Size(max = 255) String name,
            @NotNull DocType docType,
            @NotBlank @Size(max = 500) String fileUrl,
            Boolean isActive) {}

    public record ContractPatch(
            @Size(max = 255) String name,
            DocType docType,
            @Size(max = 500) String fileUrl,
            Boolean isActive) {}

    public record ContractView(Long contractId, String name, DocType docType, String fileUrl,
                               Boolean isActive, LocalDateTime createdAt) {
        static ContractView of(Contract c) {
            return new ContractView(c.getContractId(), c.getName(), c.getDocType(),
                    c.getFileUrl(), c.getIsActive(), c.getCreatedAt());
        }
    }

    @GetMapping
    public PageResponse<ContractView> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(
                repo.findAll(PageRequest.of(page, size)).map(ContractView::of));
    }

    @GetMapping("/{id}")
    public ContractView get(@PathVariable Long id) {
        return ContractView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Contract " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<ContractView> create(@Valid @RequestBody ContractCreate dto) {
        Contract c = new Contract();
        c.setName(dto.name());
        c.setDocType(dto.docType());
        c.setFileUrl(dto.fileUrl());
        c.setIsActive(dto.isActive() != null ? dto.isActive() : true);
        return ResponseEntity.status(201).body(ContractView.of(repo.save(c)));
    }

    @PutMapping("/{id}")
    public ContractView replace(@PathVariable Long id, @Valid @RequestBody ContractCreate dto) {
        Contract c = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Contract " + id + " not found"));
        c.setName(dto.name());
        c.setDocType(dto.docType());
        c.setFileUrl(dto.fileUrl());
        if (dto.isActive() != null) c.setIsActive(dto.isActive());
        return ContractView.of(repo.save(c));
    }

    @PatchMapping("/{id}")
    public ContractView patch(@PathVariable Long id, @Valid @RequestBody ContractPatch dto) {
        Contract c = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Contract " + id + " not found"));
        if (dto.name() != null) c.setName(dto.name());
        if (dto.docType() != null) c.setDocType(dto.docType());
        if (dto.fileUrl() != null) c.setFileUrl(dto.fileUrl());
        if (dto.isActive() != null) c.setIsActive(dto.isActive());
        return ContractView.of(repo.save(c));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Contract " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}