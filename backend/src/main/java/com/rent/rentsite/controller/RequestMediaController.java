package com.rent.rentsite.controller;

import com.rent.rentsite.entity.RequestMedia;
import com.rent.rentsite.entity.enums.MediaType;
import com.rent.rentsite.service.RequestMediaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/request-media")
public class RequestMediaController {

    private final RequestMediaService requestMediaService;

    public RequestMediaController(RequestMediaService requestMediaService) {
        this.requestMediaService = requestMediaService;
    }

    public record RequestMediaCreate(
        @NotNull Long requestId,
        @NotBlank @Size(max = 500) String fileUrl,
        @NotNull MediaType mediaType
    ) {}

    public record RequestMediaView(
        Long mediaId,
        Long requestId,
        String fileUrl,
        MediaType mediaType,
        LocalDateTime createdAt
    ) {
        static RequestMediaView of(RequestMedia media) {
            return new RequestMediaView(
                media.getMediaId(),
                media.getRequestId(),
                media.getFileUrl(),
                media.getMediaType(),
                media.getCreatedAt()
            );
        }
    }

    @GetMapping
    public PageResponse<RequestMediaView> list(
        @RequestParam(name = "request_id") Long requestId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        Authentication authentication
    ) {
        var pageable = PageRequest.of(page, size);

        var result = requestMediaService.findByRequestId(
            requestId,
            pageable,
            authentication
        );

        return PageResponse.of(result.map(RequestMediaView::of));
    }

    @GetMapping("/{id}")
    public RequestMediaView get(
        @PathVariable Long id,
        Authentication authentication
    ) {
        return RequestMediaView.of(requestMediaService.get(id, authentication));
    }

    @PostMapping
    public ResponseEntity<RequestMediaView> create(
        @Valid @RequestBody RequestMediaCreate dto,
        Authentication authentication
    ) {
        RequestMedia media = requestMediaService.create(
            dto.requestId(),
            dto.fileUrl(),
            dto.mediaType(),
            authentication
        );

        return ResponseEntity.status(201).body(RequestMediaView.of(media));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
        @PathVariable Long id,
        Authentication authentication
    ) {
        requestMediaService.delete(id, authentication);

        return ResponseEntity.noContent().build();
    }
}
