package com.rent.rentsite.controller;

import com.rent.rentsite.entity.ContractTemplate;
import com.rent.rentsite.entity.enums.DocType;
import com.rent.rentsite.repository.ContractTemplateRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/contract-templates")
public class ContractTemplateController {

    private final ContractTemplateRepository repo;

    public ContractTemplateController(ContractTemplateRepository repo) {
        this.repo = repo;
    }

    public record ContractTemplateCreate(
            @NotBlank @Size(max = 255) String name,
            @NotNull DocType type,
            @NotBlank @Size(max = 500) String fileUrl,
            Long ownerId,
            @Min(1) Integer version) {}

    public record ContractTemplatePatch(
            @Size(max = 255) String name,
            DocType type,
            @Size(max = 500) String fileUrl,
            Long ownerId,
            @Min(1) Integer version) {}

    public record ContractTemplateView(Long templateId, String name, DocType type,
                                       String fileUrl, Long ownerId, Integer version,
                                       LocalDateTime createdAt) {
        static ContractTemplateView of(ContractTemplate t) {
            return new ContractTemplateView(t.getTemplateId(), t.getName(), t.getType(),
                    t.getFileUrl(), t.getOwnerId(), t.getVersion(), t.getCreatedAt());
        }
    }

    @GetMapping
    public PageResponse<ContractTemplateView> list(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @RequestParam(required = false) DocType type,
                                                   @RequestParam(name = "owner_id", required = false) Long ownerId) {
        var p = PageRequest.of(page, size);
        var r = (type != null && ownerId != null)
                ? repo.findByTypeAndOwnerId(type, ownerId, p)
                : type != null ? repo.findByType(type, p)
                : ownerId != null ? repo.findByOwnerId(ownerId, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(ContractTemplateView::of));
    }

    @GetMapping("/{id}")
    public ContractTemplateView get(@PathVariable Long id) {
        return ContractTemplateView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("ContractTemplate " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<ContractTemplateView> create(
            @Valid @RequestBody ContractTemplateCreate dto) {
        ContractTemplate t = new ContractTemplate();
        t.setName(dto.name());
        t.setType(dto.type());
        t.setFileUrl(dto.fileUrl());
        t.setOwnerId(dto.ownerId());
        t.setVersion(dto.version() != null ? dto.version() : 1);
        return ResponseEntity.status(201).body(ContractTemplateView.of(repo.save(t)));
    }

    @PutMapping("/{id}")
    public ContractTemplateView replace(@PathVariable Long id,
                                        @Valid @RequestBody ContractTemplateCreate dto) {
        ContractTemplate t = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("ContractTemplate " + id + " not found"));
        t.setName(dto.name());
        t.setType(dto.type());
        t.setFileUrl(dto.fileUrl());
        t.setOwnerId(dto.ownerId());
        if (dto.version() != null) t.setVersion(dto.version());
        return ContractTemplateView.of(repo.save(t));
    }

    @PatchMapping("/{id}")
    public ContractTemplateView patch(@PathVariable Long id,
                                      @Valid @RequestBody ContractTemplatePatch dto) {
        ContractTemplate t = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("ContractTemplate " + id + " not found"));
        if (dto.name() != null) t.setName(dto.name());
        if (dto.type() != null) t.setType(dto.type());
        if (dto.fileUrl() != null) t.setFileUrl(dto.fileUrl());
        if (dto.ownerId() != null) t.setOwnerId(dto.ownerId());
        if (dto.version() != null) t.setVersion(dto.version());
        return ContractTemplateView.of(repo.save(t));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("ContractTemplate " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}