package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.enums.RentPeriod;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.RentRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/rents")
public class RentController {

    private final RentRepository repo;

    public RentController(RentRepository repo) {
        this.repo = repo;
    }

    public record RentCreate(
            @NotNull Long flatId,
            @NotNull Long tenantId,
            Long contractId,
            Long handoverActId,
            Long returnActId,
            @NotNull LocalDateTime startAt,
            @NotNull LocalDateTime endAt,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal rentAmount,
            BigDecimal depositAmount,
            RentStatus status,
            @NotNull RentPeriod rentPeriod) {}

    public record RentPatch(
            Long flatId,
            Long tenantId,
            Long contractId,
            Long handoverActId,
            Long returnActId,
            LocalDateTime startAt,
            LocalDateTime endAt,
            @DecimalMin(value = "0.0", inclusive = false) BigDecimal rentAmount,
            BigDecimal depositAmount,
            RentStatus status,
            RentPeriod rentPeriod) {}

    public record RentStatusChange(@NotNull RentStatus status) {}

    public record RentView(Long rentId, Long flatId, Long tenantId, Long contractId,
                           Long handoverActId, Long returnActId,
                           LocalDateTime startAt, LocalDateTime endAt,
                           BigDecimal rentAmount, BigDecimal depositAmount,
                           RentStatus status, RentPeriod rentPeriod) {
        static RentView of(Rent r) {
            return new RentView(r.getRentId(), r.getFlatId(), r.getTenantId(),
                    r.getContractId(), r.getHandoverActId(), r.getReturnActId(),
                    r.getStartAt(), r.getEndAt(), r.getRentAmount(),
                    r.getDepositAmount(), r.getStatus(), r.getRentPeriod());
        }
    }

    @GetMapping
    public PageResponse<RentView> list(@RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size,
                                       @RequestParam(name = "flat_id", required = false) Long flatId,
                                       @RequestParam(name = "tenant_id", required = false) Long tenantId,
                                       @RequestParam(name = "contract_id", required = false) Long contractId,
                                       @RequestParam(required = false) RentStatus status) {
        var p = PageRequest.of(page, size);
        var r = flatId != null ? repo.findByFlatId(flatId, p)
                : tenantId != null ? repo.findByTenantId(tenantId, p)
                : contractId != null ? repo.findByContractId(contractId, p)
                : status != null ? repo.findByStatus(status, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(RentView::of));
    }

    @GetMapping("/{id}")
    public RentView get(@PathVariable Long id) {
        return RentView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Rent " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<RentView> create(@Valid @RequestBody RentCreate dto) {
        Rent r = new Rent();
        r.setFlatId(dto.flatId());
        r.setTenantId(dto.tenantId());
        r.setContractId(dto.contractId());
        r.setHandoverActId(dto.handoverActId());
        r.setReturnActId(dto.returnActId());
        r.setStartAt(dto.startAt());
        r.setEndAt(dto.endAt());
        r.setRentAmount(dto.rentAmount());
        r.setDepositAmount(dto.depositAmount());
        r.setStatus(dto.status() != null ? dto.status() : RentStatus.pending);
        r.setRentPeriod(dto.rentPeriod());
        return ResponseEntity.status(201).body(RentView.of(repo.save(r)));
    }

    @PutMapping("/{id}")
    public RentView replace(@PathVariable Long id, @Valid @RequestBody RentCreate dto) {
        Rent r = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Rent " + id + " not found"));
        r.setFlatId(dto.flatId());
        r.setTenantId(dto.tenantId());
        r.setContractId(dto.contractId());
        r.setHandoverActId(dto.handoverActId());
        r.setReturnActId(dto.returnActId());
        r.setStartAt(dto.startAt());
        r.setEndAt(dto.endAt());
        r.setRentAmount(dto.rentAmount());
        r.setDepositAmount(dto.depositAmount());
        if (dto.status() != null) r.setStatus(dto.status());
        r.setRentPeriod(dto.rentPeriod());
        return RentView.of(repo.save(r));
    }

    @PatchMapping("/{id}")
    public RentView patch(@PathVariable Long id, @Valid @RequestBody RentPatch dto) {
        Rent r = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Rent " + id + " not found"));
        if (dto.flatId() != null) r.setFlatId(dto.flatId());
        if (dto.tenantId() != null) r.setTenantId(dto.tenantId());
        if (dto.contractId() != null) r.setContractId(dto.contractId());
        if (dto.handoverActId() != null) r.setHandoverActId(dto.handoverActId());
        if (dto.returnActId() != null) r.setReturnActId(dto.returnActId());
        if (dto.startAt() != null) r.setStartAt(dto.startAt());
        if (dto.endAt() != null) r.setEndAt(dto.endAt());
        if (dto.rentAmount() != null) r.setRentAmount(dto.rentAmount());
        if (dto.depositAmount() != null) r.setDepositAmount(dto.depositAmount());
        if (dto.status() != null) r.setStatus(dto.status());
        if (dto.rentPeriod() != null) r.setRentPeriod(dto.rentPeriod());
        return RentView.of(repo.save(r));
    }

    @PatchMapping("/{id}/status")
    public RentView changeStatus(@PathVariable Long id, @Valid @RequestBody RentStatusChange dto) {
        Rent r = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Rent " + id + " not found"));
        if (r.getStatus() == RentStatus.finished && dto.status() == RentStatus.active) {
            throw new DataIntegrityViolationException(
                    "Нельзя активировать завершённую аренду");
        }
        r.setStatus(dto.status());
        return RentView.of(repo.save(r));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Rent " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}