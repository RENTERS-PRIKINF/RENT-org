package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Landlord;
import com.rent.rentsite.repository.LandlordRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/landlords")
public class LandlordController {

    private final LandlordRepository repo;

    public LandlordController(LandlordRepository repo) {
        this.repo = repo;
    }

    public record LandlordCreate(
            @NotNull Long userId,
            @Size(max = 255) String companyName,
            String notes) {}

    public record LandlordPatch(
            Long userId,
            @Size(max = 255) String companyName,
            String notes) {}

    public record LandlordView(Long landlordId, Long userId, String companyName, String notes) {
        static LandlordView of(Landlord l) {
            return new LandlordView(l.getLandlordId(), l.getUserId(),
                    l.getCompanyName(), l.getNotes());
        }
    }

    @GetMapping
    public PageResponse<LandlordView> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(name = "user_id", required = false) Long userId) {
        var p = PageRequest.of(page, size);
        var r = userId != null ? repo.findByUserId(userId, p) : repo.findAll(p);
        return PageResponse.of(r.map(LandlordView::of));
    }

    @GetMapping("/{id}")
    public LandlordView get(@PathVariable Long id) {
        return LandlordView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Landlord " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<LandlordView> create(@Valid @RequestBody LandlordCreate dto) {
        Landlord l = new Landlord();
        l.setUserId(dto.userId());
        l.setCompanyName(dto.companyName());
        l.setNotes(dto.notes());
        return ResponseEntity.status(201).body(LandlordView.of(repo.save(l)));
    }

    @PutMapping("/{id}")
    public LandlordView replace(@PathVariable Long id, @Valid @RequestBody LandlordCreate dto) {
        Landlord l = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Landlord " + id + " not found"));
        l.setUserId(dto.userId());
        l.setCompanyName(dto.companyName());
        l.setNotes(dto.notes());
        return LandlordView.of(repo.save(l));
    }

    @PatchMapping("/{id}")
    public LandlordView patch(@PathVariable Long id, @Valid @RequestBody LandlordPatch dto) {
        Landlord l = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Landlord " + id + " not found"));
        if (dto.userId() != null) l.setUserId(dto.userId());
        if (dto.companyName() != null) l.setCompanyName(dto.companyName());
        if (dto.notes() != null) l.setNotes(dto.notes());
        return LandlordView.of(repo.save(l));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Landlord " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}