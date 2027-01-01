package com.rent.rentsite.controller;

import com.rent.rentsite.entity.RentAmendment;
import com.rent.rentsite.entity.enums.RentPeriod;
import com.rent.rentsite.repository.RentAmendmentRepository;
import com.rent.rentsite.service.RentAmendmentService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/rent-amendments")
public class RentAmendmentController {

    private final RentAmendmentRepository repo;
    private final RentAmendmentService service;

    public RentAmendmentController(
        RentAmendmentRepository repo,
        RentAmendmentService service
    ) {
        this.repo = repo;
        this.service = service;
    }

    public record RentAmendmentCreate(
        @NotNull Long rentId,
        Long contractId,
        LocalDate changeDate,
        String description,

        @DecimalMin(value = "0.0", inclusive = false)
        @Digits(integer = 13, fraction = 2)
        BigDecimal rentAmount,

        @DecimalMin(value = "0.0", inclusive = false)
        @Digits(integer = 13, fraction = 2)
        BigDecimal depositAmount,

        LocalDateTime endAt,
        RentPeriod rentPeriod
    ) {}

    public record RentAmendmentView(
        Long amendmentId,
        Long rentId,
        Long contractId,
        LocalDate changeDate,
        String description,
        Map<String, Map<String, Object>> changes
    ) {
        static RentAmendmentView of(RentAmendment amendment) {
            return new RentAmendmentView(
                amendment.getAmendmentId(),
                amendment.getRentId(),
                amendment.getContractId(),
                amendment.getChangeDate(),
                amendment.getDescription(),
                amendment.getChanges()
            );
        }
    }

    @GetMapping
    public PageResponse<RentAmendmentView> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(name = "rent_id", required = false) Long rentId,
        @RequestParam(name = "contract_id", required = false) Long contractId
    ) {
        var p = PageRequest.of(page, size);

        var r =
            rentId != null
                ? repo.findByRentId(rentId, p)
                : contractId != null
                  ? repo.findByContractId(contractId, p)
                  : repo.findAll(p);

        return PageResponse.of(r.map(RentAmendmentView::of));
    }

    @GetMapping("/{id}")
    public RentAmendmentView get(@PathVariable Long id) {
        return RentAmendmentView.of(
            repo
                .findById(id)
                .orElseThrow(() ->
                    new EntityNotFoundException(
                        "RentAmendment " + id + " not found"
                    )
                )
        );
    }

    @PostMapping
    public ResponseEntity<RentAmendmentView> create(
        @Valid @RequestBody RentAmendmentCreate dto,
        Authentication authentication
    ) {
        RentAmendment amendment = service.create(
            dto.rentId(),
            dto.contractId(),
            dto.changeDate(),
            dto.description(),
            dto.rentAmount(),
            dto.depositAmount(),
            dto.endAt(),
            dto.rentPeriod(),
            authentication
        );

        return ResponseEntity.status(201).body(RentAmendmentView.of(amendment));
    }

    @RequestMapping(
        value = "/{id}",
        method = {
            RequestMethod.PUT,
            RequestMethod.PATCH,
            RequestMethod.DELETE,
        }
    )
    public void rejectModification(@PathVariable Long id) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Применённые допсоглашения нельзя изменять или удалять"
        );
    }
}
