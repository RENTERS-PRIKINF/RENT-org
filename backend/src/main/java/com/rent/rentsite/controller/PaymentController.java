package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Payment;
import com.rent.rentsite.entity.enums.PaymentDirection;
import com.rent.rentsite.entity.enums.PaymentType;
import com.rent.rentsite.entity.enums.PaymentStatus;
import com.rent.rentsite.repository.PaymentRepository;
import com.rent.rentsite.service.PaymentService;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository repo;
    private final PaymentService paymentService;

    public PaymentController(PaymentRepository repo, PaymentService paymentService) {
        this.repo = repo;
        this.paymentService = paymentService;
    }

    public record PaymentCreate(
            @NotNull Long rentId,
            LocalDateTime paymentDate,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal amount,
            @NotNull PaymentType type,
            @NotNull PaymentDirection direction,
            String comment) {}

    public record PaymentPatch(
            Long rentId,
            LocalDateTime paymentDate,
            @DecimalMin(value = "0.0", inclusive = false) BigDecimal amount,
            PaymentType type,
            PaymentDirection direction,
            String comment) {}

    public record PaymentView(
            Long paymentId,
            Long rentId,
            LocalDateTime paymentDate,
            BigDecimal amount,
            PaymentType type,
            PaymentDirection direction,
            String comment,
            PaymentStatus status
    ) {
        static PaymentView of(Payment p) {
            return new PaymentView(
                    p.getPaymentId(),
                    p.getRentId(),
                    p.getPaymentDate(),
                    p.getAmount(),
                    p.getType(),
                    p.getDirection(),
                    p.getComment(),
                    p.getStatus()
            );
        }
    }

    @GetMapping
    public PageResponse<PaymentView> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(name = "rent_id", required = false)
            Long rentId,
            @RequestParam(required = false) PaymentType type,
            @RequestParam(required = false) PaymentDirection direction,
            @RequestParam(required = false) PaymentStatus status
    ) {
        var p = PageRequest.of(page, size);

        Specification<Payment> spec = (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();

            if (rentId != null) {
                predicates.add(cb.equal(root.get("rentId"), rentId));
            }

            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }

            if (direction != null) {
                predicates.add(
                        cb.equal(root.get("direction"), direction)
                );
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return PageResponse.of(
                repo.findAll(spec, p).map(PaymentView::of)
        );
    }

    @GetMapping("/{id}")
    public PaymentView get(@PathVariable Long id) {
        return PaymentView.of(
                repo.findById(id).orElseThrow(
                        () -> new EntityNotFoundException(
                                "Payment " + id + " not found"
                        )
                )
        );
    }

    @PostMapping
    public ResponseEntity<PaymentView> create(
            @Valid @RequestBody PaymentCreate dto,
            Authentication authentication
    ) {
        Payment p = new Payment();

        p.setRentId(dto.rentId());

        if (dto.paymentDate() != null) {
            p.setPaymentDate(dto.paymentDate());
        }

        p.setAmount(dto.amount());
        p.setType(dto.type());
        p.setDirection(dto.direction());
        p.setComment(dto.comment());

        return ResponseEntity.status(201).body(
                PaymentView.of(
                        paymentService.create(p, authentication)
                )
        );
    }

    @PatchMapping("/{id}/confirm")
    public PaymentView confirm(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return PaymentView.of(
                paymentService.confirm(id, authentication)
        );
    }

    @PutMapping("/{id}")
    @Transactional
    public PaymentView replace(
            @PathVariable Long id,
            @Valid @RequestBody PaymentCreate dto,
            Authentication authentication
    ) {
        Payment p = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException(
                        "Payment " + id + " not found"
                )
        );

        paymentService.checkLandlordAccess(
                p.getRentId(), authentication
        );

        paymentService.checkLandlordAccess(
                dto.rentId(), authentication
        );

        p.setRentId(dto.rentId());

        if (dto.paymentDate() != null) {
            p.setPaymentDate(dto.paymentDate());
        }

        p.setAmount(dto.amount());
        p.setType(dto.type());
        p.setDirection(dto.direction());
        p.setComment(dto.comment());

        return PaymentView.of(repo.save(p));
    }

    @PatchMapping("/{id}")
    @Transactional
    public PaymentView patch(
            @PathVariable Long id,
            @Valid @RequestBody PaymentPatch dto,
            Authentication authentication
    ) {
        Payment p = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException(
                        "Payment " + id + " not found"
                )
        );

        paymentService.checkLandlordAccess(
                p.getRentId(), authentication
        );

        if (dto.rentId() != null) {
            paymentService.checkLandlordAccess(
                    dto.rentId(), authentication
            );

            p.setRentId(dto.rentId());
        }

        if (dto.paymentDate() != null) {
            p.setPaymentDate(dto.paymentDate());
        }

        if (dto.amount() != null) {
            p.setAmount(dto.amount());
        }

        if (dto.type() != null) {
            p.setType(dto.type());
        }

        if (dto.direction() != null) {
            p.setDirection(dto.direction());
        }

        if (dto.comment() != null) {
            p.setComment(dto.comment());
        }

        return PaymentView.of(repo.save(p));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Payment payment = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException(
                        "Payment " + id + " not found"
                )
        );

        paymentService.checkLandlordAccess(
                payment.getRentId(), authentication
        );

        repo.delete(payment);

        return ResponseEntity.noContent().build();
    }
}