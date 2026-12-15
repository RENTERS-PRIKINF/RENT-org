package com.rent.rentsite.controller;

import com.rent.rentsite.entity.MeterReading;
import com.rent.rentsite.repository.MeterReadingRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/meter-readings")
public class MeterReadingController {

    private final MeterReadingRepository repo;

    public MeterReadingController(MeterReadingRepository repo) {
        this.repo = repo;
    }

    public record MeterReadingCreate(
            @NotNull Long meterId,
            LocalDateTime readingDate,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal value,
            @Size(max = 500) String photoUrl,
            @NotNull Long enteredBy) {}

    public record MeterReadingPatch(
            Long meterId,
            LocalDateTime readingDate,
            @DecimalMin(value = "0.0", inclusive = false) BigDecimal value,
            @Size(max = 500) String photoUrl,
            Long enteredBy) {}

    public record MeterReadingView(Long readingId, Long meterId, LocalDateTime readingDate,
                                   BigDecimal value, String photoUrl, Long enteredBy) {
        static MeterReadingView of(MeterReading r) {
            return new MeterReadingView(r.getReadingId(), r.getMeterId(),
                    r.getReadingDate(), r.getValue(), r.getPhotoUrl(), r.getEnteredBy());
        }
    }

    @GetMapping
    public PageResponse<MeterReadingView> list(@RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(name = "meter_id", required = false) Long meterId) {
        var p = PageRequest.of(page, size);
        var r = meterId != null ? repo.findByMeterId(meterId, p) : repo.findAll(p);
        return PageResponse.of(r.map(MeterReadingView::of));
    }

    @GetMapping("/{id}")
    public MeterReadingView get(@PathVariable Long id) {
        return MeterReadingView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("MeterReading " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<MeterReadingView> create(
            @Valid @RequestBody MeterReadingCreate dto) {
        MeterReading r = new MeterReading();
        r.setMeterId(dto.meterId());
        if (dto.readingDate() != null) r.setReadingDate(dto.readingDate());
        r.setValue(dto.value());
        r.setPhotoUrl(dto.photoUrl());
        r.setEnteredBy(dto.enteredBy());
        return ResponseEntity.status(201).body(MeterReadingView.of(repo.save(r)));
    }

    @PutMapping("/{id}")
    public MeterReadingView replace(@PathVariable Long id,
                                    @Valid @RequestBody MeterReadingCreate dto) {
        MeterReading r = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("MeterReading " + id + " not found"));
        r.setMeterId(dto.meterId());
        if (dto.readingDate() != null) r.setReadingDate(dto.readingDate());
        r.setValue(dto.value());
        r.setPhotoUrl(dto.photoUrl());
        r.setEnteredBy(dto.enteredBy());
        return MeterReadingView.of(repo.save(r));
    }

    @PatchMapping("/{id}")
    public MeterReadingView patch(@PathVariable Long id,
                                  @Valid @RequestBody MeterReadingPatch dto) {
        MeterReading r = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("MeterReading " + id + " not found"));
        if (dto.meterId() != null) r.setMeterId(dto.meterId());
        if (dto.readingDate() != null) r.setReadingDate(dto.readingDate());
        if (dto.value() != null) r.setValue(dto.value());
        if (dto.photoUrl() != null) r.setPhotoUrl(dto.photoUrl());
        if (dto.enteredBy() != null) r.setEnteredBy(dto.enteredBy());
        return MeterReadingView.of(repo.save(r));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("MeterReading " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}