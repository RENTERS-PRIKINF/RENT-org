package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Flat;
import com.rent.rentsite.entity.enums.FlatStatus;
import com.rent.rentsite.repository.FlatRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/flats")
public class FlatController {

    private final FlatRepository repo;

    public FlatController(FlatRepository repo) {
        this.repo = repo;
    }

    private static final Map<FlatStatus, Set<FlatStatus>> ALLOWED_TRANSITIONS = Map.of(
            FlatStatus.available,  Set.of(FlatStatus.rented, FlatStatus.booked, FlatStatus.renovation),
            FlatStatus.booked,     Set.of(FlatStatus.rented, FlatStatus.available, FlatStatus.renovation),
            FlatStatus.rented,     Set.of(),                    // rented меняется только через завершение аренды
            FlatStatus.renovation, Set.of(FlatStatus.available)
    );

    public record FlatCreate(
            @NotNull Long landlordId,
            @NotBlank @Size(max = 250) String address,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) Double area,
            @NotNull @Min(1) Integer rooms,
            Integer floor,
            @Size(max = 25) String cadastralNumber,
            FlatStatus status,
            @Size(max = 1000) String description) {}

    public record FlatPatch(
            Long landlordId,
            @Size(max = 250) String address,
            @DecimalMin(value = "0.0", inclusive = false) Double area,
            @Min(1) Integer rooms,
            Integer floor,
            @Size(max = 25) String cadastralNumber,
            FlatStatus status,
            @Size(max = 1000) String description) {}

    public record FlatStatusChange(@NotNull FlatStatus status) {}

    public record FlatView(Long flatId, Long landlordId, String address, Double area,
                           Integer rooms, Integer floor, String cadastralNumber,
                           FlatStatus status, String description, LocalDateTime createdAt) {
        static FlatView of(Flat f) {
            return new FlatView(
                    f.getFlatId(),
                    f.getLandlordId(),
                    f.getAddress(),
                    f.getArea(),
                    f.getRooms(),
                    f.getFloor(),
                    f.getCadastralNumber(),
                    f.getStatus(),
                    f.getDescription(),
                    f.getCreatedAt());
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<FlatView> list(@RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size,
                                       @RequestParam(name = "landlord_id", required = false) Long landlordId,
                                       @RequestParam(required = false) FlatStatus status) {
        var p = PageRequest.of(page, size);
        var r = (landlordId != null && status != null)
                ? repo.findByLandlordIdAndStatus(landlordId, status, p)
                : landlordId != null ? repo.findByLandlordId(landlordId, p)
                : status != null ? repo.findByStatus(status, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(FlatView::of));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public FlatView get(@PathVariable Long id) {
        return FlatView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Flat " + id + " not found")));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<FlatView> create(@Valid @RequestBody FlatCreate dto) {
        Flat f = new Flat();
        f.setLandlordId(dto.landlordId());
        f.setAddress(dto.address());
        f.setArea(dto.area());
        f.setRooms(dto.rooms());
        f.setFloor(dto.floor());
        f.setCadastralNumber(dto.cadastralNumber());
        f.setStatus(FlatStatus.available);          // Вновь созданная квартира всегда available; статус из DTO игнорируется
        f.setDescription(dto.description());
        return ResponseEntity.status(201).body(FlatView.of(repo.save(f)));
    }

    @PutMapping("/{id}")
    @Transactional
    public FlatView replace(@PathVariable Long id, @Valid @RequestBody FlatCreate dto) {
        Flat f = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Flat " + id + " not found"));
        f.setLandlordId(dto.landlordId());
        f.setAddress(dto.address());
        f.setArea(dto.area());
        f.setRooms(dto.rooms());
        f.setFloor(dto.floor());
        f.setCadastralNumber(dto.cadastralNumber());
        if (dto.status() != null) applyStatusTransition(f, dto.status());
        f.setDescription(dto.description());
        return FlatView.of(repo.save(f));
    }

    @PatchMapping("/{id}")
    @Transactional
    public FlatView patch(@PathVariable Long id, @Valid @RequestBody FlatPatch dto) {
        Flat f = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Flat " + id + " not found"));
        if (dto.landlordId() != null) f.setLandlordId(dto.landlordId());
        if (dto.address() != null) f.setAddress(dto.address());
        if (dto.area() != null) f.setArea(dto.area());
        if (dto.rooms() != null) f.setRooms(dto.rooms());
        if (dto.floor() != null) f.setFloor(dto.floor());
        if (dto.cadastralNumber() != null) f.setCadastralNumber(dto.cadastralNumber());
        if (dto.status() != null) applyStatusTransition(f, dto.status());
        if (dto.description() != null) f.setDescription(dto.description());
        return FlatView.of(repo.save(f));
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public FlatView changeStatus(@PathVariable Long id,
                                 @Valid @RequestBody FlatStatusChange dto) {
        Flat f = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Flat " + id + " not found"));
        applyStatusTransition(f, dto.status());
        return FlatView.of(repo.save(f));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Flat " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private void applyStatusTransition(Flat f, FlatStatus next) {
        if (f.getStatus() == next) return;
        Set<FlatStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(f.getStatus(), Set.of());
        if (!allowed.contains(next)) {
            throw new DataIntegrityViolationException(
                    "Недопустимый переход статуса квартиры: " + f.getStatus() + " -> " + next);
        }
        f.setStatus(next);
    }
}