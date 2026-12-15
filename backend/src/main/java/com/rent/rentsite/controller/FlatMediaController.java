package com.rent.rentsite.controller;

import com.rent.rentsite.entity.FlatMedia;
import com.rent.rentsite.entity.enums.MediaType;
import com.rent.rentsite.repository.FlatMediaRepository;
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
@RequestMapping("/api/flat-media")
public class FlatMediaController {

    private final FlatMediaRepository repo;

    public FlatMediaController(FlatMediaRepository repo) {
        this.repo = repo;
    }

    public record FlatMediaCreate(
            @NotNull Long flatId,
            @NotBlank @Size(max = 500) String fileUrl,
            @NotNull MediaType mediaType) {}

    public record FlatMediaPatch(
            Long flatId,
            @Size(max = 500) String fileUrl,
            MediaType mediaType) {}

    public record FlatMediaView(Long mediaId, Long flatId, String fileUrl,
                                MediaType mediaType, LocalDateTime createdAt) {
        static FlatMediaView of(FlatMedia m) {
            return new FlatMediaView(m.getMediaId(), m.getFlatId(), m.getFileUrl(),
                    m.getMediaType(), m.getCreatedAt());
        }
    }

    @GetMapping
    public PageResponse<FlatMediaView> list(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size,
                                            @RequestParam(name = "flat_id", required = false) Long flatId) {
        var p = PageRequest.of(page, size);
        var r = flatId != null ? repo.findByFlatId(flatId, p) : repo.findAll(p);
        return PageResponse.of(r.map(FlatMediaView::of));
    }

    @GetMapping("/{id}")
    public FlatMediaView get(@PathVariable Long id) {
        return FlatMediaView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("FlatMedia " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<FlatMediaView> create(@Valid @RequestBody FlatMediaCreate dto) {
        FlatMedia m = new FlatMedia();
        m.setFlatId(dto.flatId());
        m.setFileUrl(dto.fileUrl());
        m.setMediaType(dto.mediaType());
        return ResponseEntity.status(201).body(FlatMediaView.of(repo.save(m)));
    }

    @PutMapping("/{id}")
    public FlatMediaView replace(@PathVariable Long id, @Valid @RequestBody FlatMediaCreate dto) {
        FlatMedia m = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("FlatMedia " + id + " not found"));
        m.setFlatId(dto.flatId());
        m.setFileUrl(dto.fileUrl());
        m.setMediaType(dto.mediaType());
        return FlatMediaView.of(repo.save(m));
    }

    @PatchMapping("/{id}")
    public FlatMediaView patch(@PathVariable Long id, @Valid @RequestBody FlatMediaPatch dto) {
        FlatMedia m = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("FlatMedia " + id + " not found"));
        if (dto.flatId() != null) m.setFlatId(dto.flatId());
        if (dto.fileUrl() != null) m.setFileUrl(dto.fileUrl());
        if (dto.mediaType() != null) m.setMediaType(dto.mediaType());
        return FlatMediaView.of(repo.save(m));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("FlatMedia " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}