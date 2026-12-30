package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Request;
import com.rent.rentsite.entity.enums.RequestStatus;
import com.rent.rentsite.service.RequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/requests")
public class RequestController {

    private final RequestService requestService;

    public RequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    public record RequestCreate(
        @NotNull Long flatId,
        @NotNull Long tenantId,
        @NotBlank String description
    ) {}

    public record RequestPatch(
        Long flatId,
        Long tenantId,
        String description,
        RequestStatus status
    ) {}

    public record RequestStatusChange(@NotNull RequestStatus status) {}

    public record RequestView(
        Long requestId,
        Long flatId,
        Long tenantId,
        LocalDateTime createdAt,
        String description,
        RequestStatus status,
        LocalDateTime resolvedAt
    ) {
        static RequestView of(Request request) {
            return new RequestView(
                request.getRequestId(),
                request.getFlatId(),
                request.getTenantId(),
                request.getCreatedAt(),
                request.getDescription(),
                request.getStatus(),
                request.getResolvedAt()
            );
        }
    }

    @GetMapping
    public PageResponse<RequestView> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(name = "flat_id", required = false) Long flatId,
        @RequestParam(name = "tenant_id", required = false) Long tenantId,
        @RequestParam(required = false) String status,
        Authentication authentication
    ) {
        var result = requestService.list(
            flatId,
            tenantId,
            parseStatus(status),
            PageRequest.of(page, size),
            authentication
        );

        return PageResponse.of(result.map(RequestView::of));
    }

    @GetMapping("/{id}")
    public RequestView get(
        @PathVariable Long id,
        Authentication authentication
    ) {
        return RequestView.of(requestService.get(id, authentication));
    }

    @PostMapping
    public ResponseEntity<RequestView> create(
        @Valid @RequestBody RequestCreate dto,
        Authentication authentication
    ) {
        Request request = requestService.create(
            dto.flatId(),
            dto.tenantId(),
            dto.description(),
            authentication
        );

        return ResponseEntity.status(201).body(RequestView.of(request));
    }

    @PutMapping("/{id}")
    public RequestView replace(
        @PathVariable Long id,
        @Valid @RequestBody RequestCreate dto,
        Authentication authentication
    ) {
        return RequestView.of(
            requestService.update(
                id,
                dto.flatId(),
                dto.tenantId(),
                dto.description(),
                null,
                authentication
            )
        );
    }

    @PatchMapping("/{id}")
    public RequestView patch(
        @PathVariable Long id,
        @Valid @RequestBody RequestPatch dto,
        Authentication authentication
    ) {
        return RequestView.of(
            requestService.update(
                id,
                dto.flatId(),
                dto.tenantId(),
                dto.description(),
                dto.status(),
                authentication
            )
        );
    }

    @PatchMapping("/{id}/status")
    public RequestView changeStatus(
        @PathVariable Long id,
        @Valid @RequestBody RequestStatusChange dto,
        Authentication authentication
    ) {
        return RequestView.of(
            requestService.changeStatus(id, dto.status(), authentication)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
        @PathVariable Long id,
        Authentication authentication
    ) {
        requestService.delete(id, authentication);

        return ResponseEntity.noContent().build();
    }

    private RequestStatus parseStatus(String status) {
        if (status == null) {
            return null;
        }

        if ("new".equals(status)) {
            return RequestStatus.new_;
        }

        try {
            return RequestStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Некорректный статус заявки"
            );
        }
    }
}
