package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.enums.RentPeriod;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.RentAmendmentRepository;
import com.rent.rentsite.repository.RentRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rents")
public class RentController {

    private final RentRepository repo;
    private final RentAmendmentRepository amendmentRepository;

    public RentController(
        RentRepository repo,
        RentAmendmentRepository amendmentRepository
    ) {
        this.repo = repo;
        this.amendmentRepository = amendmentRepository;
    }

    private static final Map<RentStatus, Set<RentStatus>> ALLOWED_TRANSITIONS =
        Map.of(
            RentStatus.pending,
            Set.of(RentStatus.active, RentStatus.terminated),
            RentStatus.active,
            Set.of(RentStatus.finished, RentStatus.terminated),
            RentStatus.finished,
            Set.of(),
            RentStatus.terminated,
            Set.of() // меняется только через завершение аренды
        );

    public record RentCreate(
        @NotNull Long flatId,
        @NotNull Long tenantId,
        Long contractId,
        Long handoverActId,
        Long returnActId,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt,
        @NotNull
        @DecimalMin(value = "0.0", inclusive = false)
        BigDecimal rentAmount,
        BigDecimal depositAmount,
        RentStatus status,
        @NotNull RentPeriod rentPeriod
    ) {}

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
        RentPeriod rentPeriod
    ) {}

    public record RentStatusChange(@NotNull RentStatus status) {}

    public record RentView(
        Long rentId,
        Long flatId,
        Long tenantId,
        Long contractId,
        Long handoverActId,
        Long returnActId,
        LocalDateTime startAt,
        LocalDateTime endAt,
        BigDecimal rentAmount,
        BigDecimal depositAmount,
        RentStatus status,
        RentPeriod rentPeriod
    ) {
        static RentView of(Rent r) {
            return new RentView(
                r.getRentId(),
                r.getFlatId(),
                r.getTenantId(),
                r.getContractId(),
                r.getHandoverActId(),
                r.getReturnActId(),
                r.getStartAt(),
                r.getEndAt(),
                r.getRentAmount(),
                r.getDepositAmount(),
                r.getStatus(),
                r.getRentPeriod()
            );
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<RentView> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(name = "flat_id", required = false) Long flatId,
        @RequestParam(name = "tenant_id", required = false) Long tenantId,
        @RequestParam(name = "contract_id", required = false) Long contractId,
        @RequestParam(required = false) RentStatus status
    ) {
        var p = PageRequest.of(page, size);
        var r =
            flatId != null
                ? repo.findByFlatId(flatId, p)
                : tenantId != null
                  ? repo.findByTenantId(tenantId, p)
                  : contractId != null
                    ? repo.findByContractId(contractId, p)
                    : status != null
                      ? repo.findByStatus(status, p)
                      : repo.findAll(p);
        return PageResponse.of(r.map(RentView::of));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public RentView get(@PathVariable Long id) {
        return RentView.of(
            repo
                .findById(id)
                .orElseThrow(() ->
                    new EntityNotFoundException("Rent " + id + " not found")
                )
        );
    }

    @PostMapping
    @Transactional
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
        r.setStatus(RentStatus.pending); // всегда pending, статус из DTO игнорируется
        r.setRentPeriod(dto.rentPeriod());
        return ResponseEntity.status(201).body(RentView.of(repo.save(r)));
    }

    @PutMapping("/{id}")
    @Transactional
    public RentView replace(
        @PathVariable Long id,
        @Valid @RequestBody RentCreate dto
    ) {
        Rent r = repo
            .findForUpdateByRentId(id)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + id + " not found")
            );

        checkTermsModification(
            r,
            dto.flatId(),
            dto.tenantId(),
            dto.startAt(),
            dto.endAt(),
            dto.rentAmount(),
            dto.depositAmount(),
            dto.rentPeriod()
        );
        r.setFlatId(dto.flatId());
        r.setTenantId(dto.tenantId());
        r.setContractId(dto.contractId());
        r.setHandoverActId(dto.handoverActId());
        r.setReturnActId(dto.returnActId());
        r.setStartAt(dto.startAt());
        r.setEndAt(dto.endAt());
        r.setRentAmount(dto.rentAmount());
        r.setDepositAmount(dto.depositAmount());
        if (dto.status() != null) applyStatusTransition(r, dto.status());
        r.setRentPeriod(dto.rentPeriod());
        return RentView.of(repo.save(r));
    }

    @PatchMapping("/{id}")
    @Transactional
    public RentView patch(
        @PathVariable Long id,
        @Valid @RequestBody RentPatch dto
    ) {
        Rent r = repo
            .findForUpdateByRentId(id)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + id + " not found")
            );
        checkTermsModification(
            r,
            dto.flatId() != null ? dto.flatId() : r.getFlatId(),
            dto.tenantId() != null ? dto.tenantId() : r.getTenantId(),
            dto.startAt() != null ? dto.startAt() : r.getStartAt(),
            dto.endAt() != null ? dto.endAt() : r.getEndAt(),
            dto.rentAmount() != null ? dto.rentAmount() : r.getRentAmount(),
            dto.depositAmount() != null
                ? dto.depositAmount()
                : r.getDepositAmount(),
            dto.rentPeriod() != null ? dto.rentPeriod() : r.getRentPeriod()
        );
        if (dto.flatId() != null) r.setFlatId(dto.flatId());
        if (dto.tenantId() != null) r.setTenantId(dto.tenantId());
        if (dto.contractId() != null) r.setContractId(dto.contractId());
        if (dto.handoverActId() != null) r.setHandoverActId(
            dto.handoverActId()
        );
        if (dto.returnActId() != null) r.setReturnActId(dto.returnActId());
        if (dto.startAt() != null) r.setStartAt(dto.startAt());
        if (dto.endAt() != null) r.setEndAt(dto.endAt());
        if (dto.rentAmount() != null) r.setRentAmount(dto.rentAmount());
        if (dto.depositAmount() != null) r.setDepositAmount(
            dto.depositAmount()
        );
        if (dto.status() != null) applyStatusTransition(r, dto.status());
        if (dto.rentPeriod() != null) r.setRentPeriod(dto.rentPeriod());
        return RentView.of(repo.save(r));
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public RentView changeStatus(
        @PathVariable Long id,
        @Valid @RequestBody RentStatusChange dto
    ) {
        Rent r = repo
            .findForUpdateByRentId(id)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + id + " not found")
            );
        applyStatusTransition(r, dto.status());
        return RentView.of(repo.save(r));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Rent rent = repo
            .findForUpdateByRentId(id)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + id + " not found")
            );

        if (amendmentRepository.existsByRentId(id)) {
            throw new DataIntegrityViolationException(
                "Нельзя удалить аренду, имеющую историю допсоглашений"
            );
        }

        repo.delete(rent);

        return ResponseEntity.noContent().build();
    }

    private void applyStatusTransition(Rent r, RentStatus next) {
        if (r.getStatus() == next) return;
        Set<RentStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(
            r.getStatus(),
            Set.of()
        );
        if (!allowed.contains(next)) {
            throw new DataIntegrityViolationException(
                "Недопустимый переход статуса аренды: " +
                    r.getStatus() +
                    " -> " +
                    next
            );
        }
        r.setStatus(next);
    }

    private void checkTermsModification(
        Rent rent,
        Long flatId,
        Long tenantId,
        LocalDateTime startAt,
        LocalDateTime endAt,
        BigDecimal rentAmount,
        BigDecimal depositAmount,
        RentPeriod rentPeriod
    ) {
        if (rent.getStatus() == RentStatus.pending) {
            return;
        }

        boolean changed =
            !Objects.equals(rent.getFlatId(), flatId) ||
            !Objects.equals(rent.getTenantId(), tenantId) ||
            !Objects.equals(rent.getStartAt(), startAt) ||
            !Objects.equals(rent.getEndAt(), endAt) ||
            !amountsEqual(rent.getRentAmount(), rentAmount) ||
            !amountsEqual(rent.getDepositAmount(), depositAmount) ||
            rent.getRentPeriod() != rentPeriod;

        if (changed) {
            throw new DataIntegrityViolationException(
                "Прямое изменение условий разрешено только для аренды " +
                    "со статусом pending. Для активной аренды " +
                    "необходимо создать допсоглашение."
            );
        }
    }

    private boolean amountsEqual(BigDecimal first, BigDecimal second) {
        if (first == null || second == null) {
            return first == second;
        }

        return first.compareTo(second) == 0;
    }
}
