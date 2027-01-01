package com.rent.rentsite.controller;

import com.rent.rentsite.entity.FlatItem;
import com.rent.rentsite.service.FlatItemService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/flat-items")
public class FlatItemController {

    private final FlatItemService service;

    public FlatItemController(FlatItemService service) {
        this.service = service;
    }

    public record FlatItemCreate(
        @NotNull Long flatId,
        @NotBlank @Size(max = 255) String name,
        @NotNull @Positive Integer quantity,
        @NotBlank String condition,
        @Size(max = 500) String photoUrl,
        String description,
        Boolean replacementRequired
    ) {}

    public record FlatItemPatch(
        Long flatId,
        @Size(max = 255) String name,
        @Positive Integer quantity,
        String condition,
        @Size(max = 500) String photoUrl,
        String description,
        Boolean replacementRequired
    ) {}

    public record FlatItemView(
        Long itemId,
        Long flatId,
        String name,
        Integer quantity,
        String condition,
        String photoUrl,
        String description,
        Boolean replacementRequired
    ) {
        static FlatItemView of(FlatItem item) {
            return new FlatItemView(
                item.getItemId(),
                item.getFlatId(),
                item.getName(),
                item.getQuantity(),
                item.getCondition(),
                item.getPhotoUrl(),
                item.getDescription(),
                item.getReplacementRequired()
            );
        }
    }

    @GetMapping
    public PageResponse<FlatItemView> list(
        @RequestParam(name = "flat_id") Long flatId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        Authentication authentication
    ) {
        var pageable = PageRequest.of(page, size);

        var result = service.findByFlatId(flatId, pageable, authentication);

        return PageResponse.of(result.map(FlatItemView::of));
    }

    @GetMapping("/{id}")
    public FlatItemView get(
        @PathVariable Long id,
        Authentication authentication
    ) {
        return FlatItemView.of(service.get(id, authentication));
    }

    @PostMapping
    public ResponseEntity<FlatItemView> create(
        @Valid @RequestBody FlatItemCreate dto,
        Authentication authentication
    ) {
        FlatItem item = toEntity(dto);

        FlatItem saved = service.create(item, authentication);

        return ResponseEntity.status(201).body(FlatItemView.of(saved));
    }

    @PutMapping("/{id}")
    public FlatItemView replace(
        @PathVariable Long id,
        @Valid @RequestBody FlatItemCreate dto,
        Authentication authentication
    ) {
        FlatItem data = toEntity(dto);

        return FlatItemView.of(service.replace(id, data, authentication));
    }

    @PatchMapping("/{id}")
    public FlatItemView patch(
        @PathVariable Long id,
        @Valid @RequestBody FlatItemPatch dto,
        Authentication authentication
    ) {
        FlatItem data = new FlatItem();

        data.setFlatId(dto.flatId());
        data.setName(dto.name());
        data.setQuantity(dto.quantity());
        data.setCondition(dto.condition());
        data.setPhotoUrl(dto.photoUrl());
        data.setDescription(dto.description());
        data.setReplacementRequired(dto.replacementRequired());

        return FlatItemView.of(service.patch(id, data, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
        @PathVariable Long id,
        Authentication authentication
    ) {
        service.delete(id, authentication);

        return ResponseEntity.noContent().build();
    }

    private FlatItem toEntity(FlatItemCreate dto) {
        FlatItem item = new FlatItem();

        item.setFlatId(dto.flatId());
        item.setName(dto.name());
        item.setQuantity(dto.quantity());
        item.setCondition(dto.condition());
        item.setPhotoUrl(dto.photoUrl());
        item.setDescription(dto.description());
        item.setReplacementRequired(dto.replacementRequired());

        return item;
    }
}
