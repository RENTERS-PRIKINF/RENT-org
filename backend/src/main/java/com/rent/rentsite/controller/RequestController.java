package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Request;
import com.rent.rentsite.entity.enums.RequestStatus;
import com.rent.rentsite.repository.RequestRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Set;

@RestController
@RequestMapping("/api/requests")
public class RequestController {

    private final RequestRepository repo;

    public RequestController(RequestRepository repo) {
        this.repo = repo;
    }

    public record RequestCreate(
            @NotNull Long flatId,
            @NotNull Long tenantId,
            @NotBlank String description) {}

    public record RequestPatch(
            Long flatId,
            Long tenantId,
            String description,
            RequestStatus status) {}

    public record RequestStatusChange(@NotNull RequestStatus status) {}

    public record RequestView(Long requestId, Long flatId, Long tenantId,
                              LocalDateTime createdAt, String description,
                              RequestStatus status, LocalDateTime resolvedAt) {
        static RequestView of(Request r) {
            return new RequestView(r.getRequestId(), r.getFlatId(), r.getTenantId(),
                    r.getCreatedAt(), r.getDescription(), r.getStatus(), r.getResolvedAt());
        }
    }

    @GetMapping
    public PageResponse<RequestView> list(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size,
                                          @RequestParam(name = "flat_id", required = false) Long flatId,
                                          @RequestParam(name = "tenant_id", required = false) Long tenantId,
                                          @RequestParam(required = false) RequestStatus status) {
        var p = PageRequest.of(page, size);
        var r = flatId != null ? repo.findByFlatId(flatId, p)
                : tenantId != null ? repo.findByTenantId(tenantId, p)
                : status != null ? repo.findByStatus(status, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(RequestView::of));
    }

    @GetMapping("/{id}")
    public RequestView get(@PathVariable Long id) {
        return RequestView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Request " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<RequestView> create(@Valid @RequestBody RequestCreate dto) {
        Request r = new Request();
        r.setFlatId(dto.flatId());
        r.setTenantId(dto.tenantId());
        r.setDescription(dto.description());
        r.setStatus(RequestStatus.new_);
        return ResponseEntity.status(201).body(RequestView.of(repo.save(r)));
    }

    @PutMapping("/{id}")
    public RequestView replace(@PathVariable Long id, @Valid @RequestBody RequestCreate dto) {
        Request r = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Request " + id + " not found"));
        r.setFlatId(dto.flatId());
        r.setTenantId(dto.tenantId());
        r.setDescription(dto.description());
        return RequestView.of(repo.save(r));
    }

    @PatchMapping("/{id}")
    public RequestView patch(@PathVariable Long id, @Valid @RequestBody RequestPatch dto) {
        Request r = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Request " + id + " not found"));
        if (dto.flatId() != null) r.setFlatId(dto.flatId());
        if (dto.tenantId() != null) r.setTenantId(dto.tenantId());
        if (dto.description() != null) r.setDescription(dto.description());
        if (dto.status() != null) {
            applyStatusTransition(r, dto.status());
        }
        return RequestView.of(repo.save(r));
    }

    @PatchMapping("/{id}/status")
    public RequestView changeStatus(@PathVariable Long id,
                                    @Valid @RequestBody RequestStatusChange dto) {
        Request r = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Request " + id + " not found"));
        applyStatusTransition(r, dto.status());
        return RequestView.of(repo.save(r));
    }

    private void applyStatusTransition(Request r, RequestStatus next) {
        Set<RequestStatus> allowed = switch (r.getStatus()) {
            case new_     -> Set.of(RequestStatus.pending, RequestStatus.rejected);
            case pending -> Set.of(RequestStatus.done, RequestStatus.rejected);
            case done, rejected -> Set.of();
        };
        if (!allowed.contains(next)) {
            throw new DataIntegrityViolationException(
                    "Недопустимый переход " + r.getStatus() + " -> " + next);
        }
        r.setStatus(next);
        if (next == RequestStatus.done || next == RequestStatus.rejected) {
            r.setResolvedAt(LocalDateTime.now());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Request " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}