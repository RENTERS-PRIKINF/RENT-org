package com.rent.rentsite.controller;

import com.rent.rentsite.entity.RentAmendment;
import com.rent.rentsite.repository.RentAmendmentRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/rent-amendments")
public class RentAmendmentController {

    private final RentAmendmentRepository repo;

    public RentAmendmentController(RentAmendmentRepository repo) {
        this.repo = repo;
    }

    public record RentAmendmentCreate(
            @NotNull Long rentId,
            Long contractId,
            LocalDateTime changeDate,
            String description) {}

    public record RentAmendmentPatch(
            Long rentId,
            Long contractId,
            LocalDateTime changeDate,
            String description) {}

    public record RentAmendmentView(Long amendmentId, Long rentId, Long contractId,
                                    LocalDateTime changeDate, String description) {
        static RentAmendmentView of(RentAmendment a) {
            return new RentAmendmentView(a.getAmendmentId(), a.getRentId(),
                    a.getContractId(), a.getChangeDate(), a.getDescription());
        }
    }

    @GetMapping
    public PageResponse<RentAmendmentView> list(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size,
                                                @RequestParam(name = "rent_id", required = false) Long rentId,
                                                @RequestParam(name = "contract_id", required = false) Long contractId) {
        var p = PageRequest.of(page, size);
        var r = rentId != null ? repo.findByRentId(rentId, p)
                : contractId != null ? repo.findByContractId(contractId, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(RentAmendmentView::of));
    }

    @GetMapping("/{id}")
    public RentAmendmentView get(@PathVariable Long id) {
        return RentAmendmentView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("RentAmendment " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<RentAmendmentView> create(
            @Valid @RequestBody RentAmendmentCreate dto) {
        RentAmendment a = new RentAmendment();
        a.setRentId(dto.rentId());
        a.setContractId(dto.contractId());
        if (dto.changeDate() != null) a.setChangeDate(dto.changeDate());
        a.setDescription(dto.description());
        return ResponseEntity.status(201).body(RentAmendmentView.of(repo.save(a)));
    }

    @PutMapping("/{id}")
    public RentAmendmentView replace(@PathVariable Long id,
                                     @Valid @RequestBody RentAmendmentCreate dto) {
        RentAmendment a = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("RentAmendment " + id + " not found"));
        a.setRentId(dto.rentId());
        a.setContractId(dto.contractId());
        if (dto.changeDate() != null) a.setChangeDate(dto.changeDate());
        a.setDescription(dto.description());
        return RentAmendmentView.of(repo.save(a));
    }

    @PatchMapping("/{id}")
    public RentAmendmentView patch(@PathVariable Long id,
                                   @Valid @RequestBody RentAmendmentPatch dto) {
        RentAmendment a = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("RentAmendment " + id + " not found"));
        if (dto.rentId() != null) a.setRentId(dto.rentId());
        if (dto.contractId() != null) a.setContractId(dto.contractId());
        if (dto.changeDate() != null) a.setChangeDate(dto.changeDate());
        if (dto.description() != null) a.setDescription(dto.description());
        return RentAmendmentView.of(repo.save(a));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("RentAmendment " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}