package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Meter;
import com.rent.rentsite.entity.enums.MeterType;
import com.rent.rentsite.repository.MeterRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/meters")
public class MeterController {

    private final MeterRepository repo;

    public MeterController(MeterRepository repo) {
        this.repo = repo;
    }

    public record MeterCreate(
            @NotNull Long flatId,
            @NotNull MeterType meterType,
            @NotBlank @Size(max = 100) String serialNumber,
            LocalDateTime verificationDate) {}

    public record MeterPatch(
            Long flatId,
            MeterType meterType,
            @Size(max = 100) String serialNumber,
            LocalDateTime verificationDate) {}

    public record MeterView(Long meterId, Long flatId, MeterType meterType,
                            String serialNumber, LocalDateTime verificationDate) {
        static MeterView of(Meter m) {
            return new MeterView(m.getMeterId(), m.getFlatId(), m.getMeterType(),
                    m.getSerialNumber(), m.getVerificationDate());
        }
    }

    @GetMapping
    public PageResponse<MeterView> list(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size,
                                        @RequestParam(name = "flat_id", required = false) Long flatId,
                                        @RequestParam(name = "meter_type", required = false) MeterType meterType) {
        var p = PageRequest.of(page, size);
        var r = flatId != null ? repo.findByFlatId(flatId, p)
                : meterType != null ? repo.findByMeterType(meterType, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(MeterView::of));
    }

    @GetMapping("/{id}")
    public MeterView get(@PathVariable Long id) {
        return MeterView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Meter " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<MeterView> create(@Valid @RequestBody MeterCreate dto) {
        Meter m = new Meter();
        m.setFlatId(dto.flatId());
        m.setMeterType(dto.meterType());
        m.setSerialNumber(dto.serialNumber());
        m.setVerificationDate(dto.verificationDate());
        return ResponseEntity.status(201).body(MeterView.of(repo.save(m)));
    }

    @PutMapping("/{id}")
    public MeterView replace(@PathVariable Long id, @Valid @RequestBody MeterCreate dto) {
        Meter m = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Meter " + id + " not found"));
        m.setFlatId(dto.flatId());
        m.setMeterType(dto.meterType());
        m.setSerialNumber(dto.serialNumber());
        m.setVerificationDate(dto.verificationDate());
        return MeterView.of(repo.save(m));
    }

    @PatchMapping("/{id}")
    public MeterView patch(@PathVariable Long id, @Valid @RequestBody MeterPatch dto) {
        Meter m = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Meter " + id + " not found"));
        if (dto.flatId() != null) m.setFlatId(dto.flatId());
        if (dto.meterType() != null) m.setMeterType(dto.meterType());
        if (dto.serialNumber() != null) m.setSerialNumber(dto.serialNumber());
        if (dto.verificationDate() != null) m.setVerificationDate(dto.verificationDate());
        return MeterView.of(repo.save(m));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Meter " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}