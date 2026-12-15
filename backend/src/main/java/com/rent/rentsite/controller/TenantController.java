package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Tenant;
import com.rent.rentsite.repository.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantRepository repo;

    public TenantController(TenantRepository repo) {
        this.repo = repo;
    }

    public record TenantCreate(
            @NotNull Long userId,
            @Size(max = 255) String passportData,
            String notes) {}

    public record TenantPatch(
            Long userId,
            @Size(max = 255) String passportData,
            String notes) {}

    public record TenantView(Long tenantId, Long userId, String passportData, String notes) {
        static TenantView of(Tenant t) {
            return new TenantView(t.getTenantId(), t.getUserId(),
                    t.getPassportData(), t.getNotes());
        }
    }

    @GetMapping
    public PageResponse<TenantView> list(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size,
                                         @RequestParam(name = "user_id", required = false) Long userId) {
        var p = PageRequest.of(page, size);
        var r = userId != null ? repo.findByUserId(userId, p) : repo.findAll(p);
        return PageResponse.of(r.map(TenantView::of));
    }

    @GetMapping("/{id}")
    public TenantView get(@PathVariable Long id) {
        return TenantView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Tenant " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<TenantView> create(@Valid @RequestBody TenantCreate dto) {
        Tenant t = new Tenant();
        t.setUserId(dto.userId());
        t.setPassportData(dto.passportData());
        t.setNotes(dto.notes());
        return ResponseEntity.status(201).body(TenantView.of(repo.save(t)));
    }

    @PutMapping("/{id}")
    public TenantView replace(@PathVariable Long id, @Valid @RequestBody TenantCreate dto) {
        Tenant t = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Tenant " + id + " not found"));
        t.setUserId(dto.userId());
        t.setPassportData(dto.passportData());
        t.setNotes(dto.notes());
        return TenantView.of(repo.save(t));
    }

    @PatchMapping("/{id}")
    public TenantView patch(@PathVariable Long id, @Valid @RequestBody TenantPatch dto) {
        Tenant t = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Tenant " + id + " not found"));
        if (dto.userId() != null) t.setUserId(dto.userId());
        if (dto.passportData() != null) t.setPassportData(dto.passportData());
        if (dto.notes() != null) t.setNotes(dto.notes());
        return TenantView.of(repo.save(t));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Tenant " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}