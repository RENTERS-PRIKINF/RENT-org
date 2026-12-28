package com.rent.rentsite.controller;

import com.rent.rentsite.entity.FlatMedia;
import com.rent.rentsite.entity.enums.MediaType;
import com.rent.rentsite.repository.FlatMediaRepository;
import com.rent.rentsite.repository.FlatRepository;
import com.rent.rentsite.service.FlatMediaService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/flat-media")
public class FlatMediaController {

    private final FlatMediaRepository repo;
    private final FlatRepository flatRepo;
    private final FlatMediaService flatMediaService;

    public FlatMediaController(
        FlatMediaRepository repo,
        FlatRepository flatRepo,
        FlatMediaService flatMediaService
    ) {
        this.repo = repo;
        this.flatRepo = flatRepo;
        this.flatMediaService = flatMediaService;
    }

    public record FlatMediaCreate(
        @NotNull Long flatId,
        @NotBlank @Size(max = 500) String fileUrl,
        @NotNull MediaType mediaType
    ) {}

    public record FlatMediaPatch(
        Long flatId,
        @Size(max = 500) String fileUrl,
        MediaType mediaType
    ) {}

    public record FlatMediaView(
        Long mediaId,
        Long flatId,
        String fileUrl,
        MediaType mediaType,
        LocalDateTime createdAt
    ) {
        static FlatMediaView of(FlatMedia m) {
            return new FlatMediaView(
                m.getMediaId(),
                m.getFlat() != null ? m.getFlat().getFlatId() : null,
                m.getFileUrl(),
                m.getMediaType(),
                m.getCreatedAt()
            );
        }
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<FlatMediaView> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(name = "flat_id", required = false) Long flatId,
        @RequestParam(name = "rent_id", required = false) Long rentId
    ) {
        var p = PageRequest.of(page, size);
        var r =
            rentId != null
                ? flatMediaService.findByRentId(rentId, flatId, p)
                : flatId != null
                  ? repo.findByFlat_FlatId(flatId, p)
                  : repo.findAll(p);
        return PageResponse.of(r.map(FlatMediaView::of));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public FlatMediaView get(@PathVariable Long id) {
        return FlatMediaView.of(
            repo
                .findById(id)
                .orElseThrow(() ->
                    new EntityNotFoundException(
                        "FlatMedia " + id + " not found"
                    )
                )
        );
    }

    @PostMapping
    @Transactional
    public ResponseEntity<FlatMediaView> create(
        @Valid @RequestBody FlatMediaCreate dto,
        Authentication authentication
    ) {
        FlatMedia saved = flatMediaService.create(
            dto.flatId(),
            dto.fileUrl(),
            dto.mediaType(),
            authentication
        );

        return ResponseEntity.status(201).body(FlatMediaView.of(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public FlatMediaView replace(
        @PathVariable Long id,
        @Valid @RequestBody FlatMediaCreate dto
    ) {
        FlatMedia m = repo
            .findById(id)
            .orElseThrow(() ->
                new EntityNotFoundException("FlatMedia " + id + " not found")
            );
        m.setFlat(flatRepo.getReferenceById(dto.flatId()));
        m.setFileUrl(dto.fileUrl());
        m.setMediaType(dto.mediaType());
        return FlatMediaView.of(repo.save(m));
    }

    @PatchMapping("/{id}")
    @Transactional
    public FlatMediaView patch(
        @PathVariable Long id,
        @Valid @RequestBody FlatMediaPatch dto
    ) {
        FlatMedia m = repo
            .findById(id)
            .orElseThrow(() ->
                new EntityNotFoundException("FlatMedia " + id + " not found")
            );
        if (dto.flatId() != null) m.setFlat(
            flatRepo.getReferenceById(dto.flatId())
        );
        if (dto.fileUrl() != null) m.setFileUrl(dto.fileUrl());
        if (dto.mediaType() != null) m.setMediaType(dto.mediaType());
        return FlatMediaView.of(repo.save(m));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("FlatMedia " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
