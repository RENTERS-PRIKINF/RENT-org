package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.enums.RentPeriod;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.RentAmendmentRepository;
import com.rent.rentsite.repository.RentRepository;
import com.rent.rentsite.service.RentAccessService;
import com.rent.rentsite.service.RentInvitationService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;


@RestController
@RequestMapping("/api/rents")
public class RentController {

    private final RentRepository rentRepository;
    private final RentAmendmentRepository amendmentRepository;
    private final RentAccessService rentAccessService;
private final RentInvitationService rentInvitationService;

    public RentController(
        RentRepository rentRepository,
        RentAmendmentRepository amendmentRepository,
        RentAccessService rentAccessService,
        RentInvitationService rentInvitationService
    ) {
        this.rentRepository = rentRepository;
        this.amendmentRepository = amendmentRepository;
        this.rentAccessService = rentAccessService;
        this.rentInvitationService = rentInvitationService;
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
        Long tenantId,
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

    public record RentCreatedView(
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
        RentPeriod rentPeriod,
        String inviteCode,
        Instant inviteExpiresAt
    ) {
        static RentCreatedView of(
                Rent rent,
                RentInvitationService.Invitation invitation
        ) {
            return new RentCreatedView(
                    rent.getRentId(),
                    rent.getFlatId(),
                    rent.getTenantId(),
                    rent.getContractId(),
                    rent.getHandoverActId(),
                    rent.getReturnActId(),
                    rent.getStartAt(),
                    rent.getEndAt(),
                    rent.getRentAmount(),
                    rent.getDepositAmount(),
                    rent.getStatus(),
                    rent.getRentPeriod(),
                    invitation != null ? invitation.code() : null,
                    invitation != null ? invitation.expiresAt() : null
            );
        }
    }

    public record InvitationAccept(
        @NotBlank
        @Size(min = 22, max = 22)
        String inviteCode
    ) {}

    public record InvitationView(
        String inviteCode,
        Instant inviteExpiresAt
    ) {
        static InvitationView of(
                RentInvitationService.Invitation invitation
        ) {
            return new InvitationView(
                    invitation.code(),
                    invitation.expiresAt()
            );
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<RentView> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(name = "flat_id", required = false)
            Long flatId,
            @RequestParam(name = "tenant_id", required = false)
            Long tenantId,
            @RequestParam(name = "contract_id", required = false)
            Long contractId,
            @RequestParam(required = false) RentStatus status,
            Authentication authentication
    ) {
        Specification<Rent> access =
                rentAccessService.accessSpecification(authentication);

        Specification<Rent> filters = (root, query, cb) -> {
            if (flatId != null) {
                return cb.equal(root.get("flatId"), flatId);
            }

            if (tenantId != null) {
                return cb.equal(root.get("tenantId"), tenantId);
            }

            if (contractId != null) {
                return cb.equal(root.get("contractId"), contractId);
            }

            if (status != null) {
                return cb.equal(root.get("status"), status);
            }

            return cb.conjunction();
        };

        var result = rentRepository.findAll(
                access.and(filters),
                PageRequest.of(page, size)
        );

        return PageResponse.of(result.map(RentView::of));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public RentView get(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Rent rent = rentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Rent " + id + " not found"
                ));

        rentAccessService.checkReadAccess(
                rent,
                authentication
        );

        return RentView.of(rent);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<RentCreatedView> create(
            @Valid @RequestBody RentCreate dto,
            Authentication authentication
    ) {
        rentAccessService.checkLandlordAccess(
                dto.flatId(),
                authentication
        );

        rentAccessService.checkTenantExists(dto.tenantId());

        Rent rent = new Rent();

        rent.setFlatId(dto.flatId());
        rent.setTenantId(dto.tenantId());
        rent.setContractId(dto.contractId());
        rent.setHandoverActId(dto.handoverActId());
        rent.setReturnActId(dto.returnActId());
        rent.setStartAt(dto.startAt());
        rent.setEndAt(dto.endAt());
        rent.setRentAmount(dto.rentAmount());
        rent.setDepositAmount(dto.depositAmount());
        rent.setStatus(RentStatus.pending);
        rent.setRentPeriod(dto.rentPeriod());

        Rent saved = rentRepository.save(rent);

        RentInvitationService.Invitation invitation = null;

        if (saved.getTenantId() == null) {
            invitation = rentInvitationService.issue(
                    saved.getRentId(),
                    authentication
            );
        }

        return ResponseEntity.status(201)
                .body(RentCreatedView.of(saved, invitation));
    }

    @PostMapping("/{id}/invitation")
    public InvitationView issueInvitation(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return InvitationView.of(
                rentInvitationService.issue(id, authentication)
        );
    }

    @PostMapping("/accept-invitation")
    public RentView acceptInvitation(
            @Valid @RequestBody InvitationAccept dto,
            Authentication authentication
    ) {
        return RentView.of(
                rentInvitationService.accept(
                        dto.inviteCode(),
                        authentication
                )
        );
    }

    @PutMapping("/{id}")
    @Transactional
    public RentView replace(
        @PathVariable Long id,
        @Valid @RequestBody RentCreate dto,
        Authentication authentication
    ) {
        Rent r = rentRepository
            .findForUpdateByRentId(id)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + id + " not found")
            );
        checkAssignmentModification(
            r,
            dto.flatId(),
            dto.tenantId(),
            authentication
        );
        checkTermsModification(
            r,
            dto.flatId(),
            dto.tenantId() != null ? dto.tenantId(): r.getTenantId(),
            dto.startAt(),
            dto.endAt(),
            dto.rentAmount(),
            dto.depositAmount(),
            dto.rentPeriod()
        );
        r.setFlatId(dto.flatId());
        r.setContractId(dto.contractId());
        r.setHandoverActId(dto.handoverActId());
        r.setReturnActId(dto.returnActId());
        r.setStartAt(dto.startAt());
        r.setEndAt(dto.endAt());
        r.setRentAmount(dto.rentAmount());
        r.setDepositAmount(dto.depositAmount());
        if (dto.status() != null) applyStatusTransition(r, dto.status());
        r.setRentPeriod(dto.rentPeriod());
        return RentView.of(rentRepository.save(r));
    }

    @PatchMapping("/{id}")
    @Transactional
    public RentView patch(
        @PathVariable Long id,
        @Valid @RequestBody RentPatch dto,
        Authentication authentication
    ) {
        Rent r = rentRepository
            .findForUpdateByRentId(id)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + id + " not found")
            );
        checkAssignmentModification(
            r,
            dto.flatId(),
            dto.tenantId(),
            authentication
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
        return RentView.of(rentRepository.save(r));
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public RentView changeStatus(
        @PathVariable Long id,
        @Valid @RequestBody RentStatusChange dto,
        Authentication authentication
    ) {
        Rent r = rentRepository
            .findForUpdateByRentId(id)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + id + " not found")
            );
        rentAccessService.checkLandlordAccess(
            r.getFlatId(),
            authentication
        );
        applyStatusTransition(r, dto.status());
        return RentView.of(rentRepository.save(r));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(
        @PathVariable Long id, 
        Authentication authentication
    ) {
        Rent rent = rentRepository
            .findForUpdateByRentId(id)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + id + " not found")
            );
        rentAccessService.checkLandlordAccess(
            rent.getFlatId(),
            authentication
        );

        if (amendmentRepository.existsByRentId(id)) {
            throw new DataIntegrityViolationException(
                "Нельзя удалить аренду, имеющую историю допсоглашений"
            );
        }

        rentRepository.delete(rent);

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/invitation")
    public ResponseEntity<Void> revokeInvitation(
            @PathVariable Long id,
            Authentication authentication
    ) {
        rentInvitationService.revoke(id, authentication);

        return ResponseEntity.noContent().build();
    }

    private void applyStatusTransition(Rent r, RentStatus next) {
        if (next == RentStatus.active && r.getTenantId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Нельзя активировать аренду без арендатора"
            );
        }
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
        if (next == RentStatus.terminated) {
            r.setInviteCodeHash(null);
            r.setInviteExpiresAt(null);
        }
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

    private void checkAssignmentModification(
        Rent rent,
        Long flatId,
        Long tenantId,
        Authentication authentication
    ) {
        rentAccessService.checkLandlordAccess(
                rent.getFlatId(),
                authentication
        );

        if (tenantId != null
                && !Objects.equals(tenantId, rent.getTenantId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Нельзя изменять арендатора существующей аренды напрямую"
            );
        }

        if (flatId != null
                && !Objects.equals(flatId, rent.getFlatId())) {
            rentAccessService.checkLandlordAccess(
                    flatId,
                    authentication
            );

            if (rent.getInviteCodeHash() != null) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Перед изменением квартиры необходимо отозвать приглашение"
                );
            }
        }
    }
}
