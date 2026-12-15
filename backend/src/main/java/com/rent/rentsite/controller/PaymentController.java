package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Payment;
import com.rent.rentsite.entity.enums.PaymentDirection;
import com.rent.rentsite.entity.enums.PaymentType;
import com.rent.rentsite.repository.PaymentRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository repo;

    public PaymentController(PaymentRepository repo) {
        this.repo = repo;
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

    public record PaymentView(Long paymentId, Long rentId, LocalDateTime paymentDate,
                              BigDecimal amount, PaymentType type, PaymentDirection direction,
                              String comment) {
        static PaymentView of(Payment p) {
            return new PaymentView(p.getPaymentId(), p.getRentId(), p.getPaymentDate(),
                    p.getAmount(), p.getType(), p.getDirection(), p.getComment());
        }
    }

    @GetMapping
    public PageResponse<PaymentView> list(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size,
                                          @RequestParam(name = "rent_id", required = false) Long rentId,
                                          @RequestParam(required = false) PaymentType type,
                                          @RequestParam(required = false) PaymentDirection direction) {
        var p = PageRequest.of(page, size);
        var r = rentId != null ? repo.findByRentId(rentId, p)
                : type != null ? repo.findByType(type, p)
                : direction != null ? repo.findByDirection(direction, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(PaymentView::of));
    }

    @GetMapping("/{id}")
    public PaymentView get(@PathVariable Long id) {
        return PaymentView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Payment " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<PaymentView> create(@Valid @RequestBody PaymentCreate dto) {
        Payment p = new Payment();
        p.setRentId(dto.rentId());
        if (dto.paymentDate() != null) p.setPaymentDate(dto.paymentDate());
        p.setAmount(dto.amount());
        p.setType(dto.type());
        p.setDirection(dto.direction());
        p.setComment(dto.comment());
        return ResponseEntity.status(201).body(PaymentView.of(repo.save(p)));
    }

    @PutMapping("/{id}")
    public PaymentView replace(@PathVariable Long id, @Valid @RequestBody PaymentCreate dto) {
        Payment p = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Payment " + id + " not found"));
        p.setRentId(dto.rentId());
        if (dto.paymentDate() != null) p.setPaymentDate(dto.paymentDate());
        p.setAmount(dto.amount());
        p.setType(dto.type());
        p.setDirection(dto.direction());
        p.setComment(dto.comment());
        return PaymentView.of(repo.save(p));
    }

    @PatchMapping("/{id}")
    public PaymentView patch(@PathVariable Long id, @Valid @RequestBody PaymentPatch dto) {
        Payment p = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Payment " + id + " not found"));
        if (dto.rentId() != null) p.setRentId(dto.rentId());
        if (dto.paymentDate() != null) p.setPaymentDate(dto.paymentDate());
        if (dto.amount() != null) p.setAmount(dto.amount());
        if (dto.type() != null) p.setType(dto.type());
        if (dto.direction() != null) p.setDirection(dto.direction());
        if (dto.comment() != null) p.setComment(dto.comment());
        return PaymentView.of(repo.save(p));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Payment " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}