package com.rent.rentsite.controller;

import com.rent.rentsite.entity.Notification;
import com.rent.rentsite.entity.enums.NotificationStatus;
import com.rent.rentsite.entity.enums.NotificationType;
import com.rent.rentsite.repository.NotificationRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Set;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository repo;

    public NotificationController(NotificationRepository repo) {
        this.repo = repo;
    }

    public record NotificationCreate(
            @NotNull Long userId,
            @NotNull NotificationType type,
            @NotBlank String message,
            @NotNull LocalDateTime scheduledAt) {}

    public record NotificationPatch(
            Long userId,
            NotificationType type,
            String message,
            LocalDateTime scheduledAt,
            NotificationStatus status) {}

    public record NotificationStatusChange(@NotNull NotificationStatus status) {}

    public record NotificationView(Long notificationId, Long userId, NotificationType type,
                                   String message, LocalDateTime scheduledAt,
                                   LocalDateTime sentAt, NotificationStatus status) {
        static NotificationView of(Notification n) {
            return new NotificationView(n.getNotificationId(), n.getUserId(), n.getType(),
                    n.getMessage(), n.getScheduledAt(), n.getSentAt(), n.getStatus());
        }
    }

    @GetMapping
    public PageResponse<NotificationView> list(@RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(name = "user_id", required = false) Long userId,
                                               @RequestParam(required = false) NotificationType type,
                                               @RequestParam(required = false) NotificationStatus status) {
        var p = PageRequest.of(page, size);
        var r = userId != null ? repo.findByUserId(userId, p)
                : type != null ? repo.findByType(type, p)
                : status != null ? repo.findByStatus(status, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(NotificationView::of));
    }

    @GetMapping("/{id}")
    public NotificationView get(@PathVariable Long id) {
        return NotificationView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Notification " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<NotificationView> create(
            @Valid @RequestBody NotificationCreate dto) {
        Notification n = new Notification();
        n.setUserId(dto.userId());
        n.setType(dto.type());
        n.setMessage(dto.message());
        n.setScheduledAt(dto.scheduledAt());
        n.setStatus(NotificationStatus.pending);
        return ResponseEntity.status(201).body(NotificationView.of(repo.save(n)));
    }

    @PutMapping("/{id}")
    public NotificationView replace(@PathVariable Long id,
                                    @Valid @RequestBody NotificationCreate dto) {
        Notification n = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Notification " + id + " not found"));
        n.setUserId(dto.userId());
        n.setType(dto.type());
        n.setMessage(dto.message());
        n.setScheduledAt(dto.scheduledAt());
        return NotificationView.of(repo.save(n));
    }

    @PatchMapping("/{id}")
    public NotificationView patch(@PathVariable Long id,
                                  @Valid @RequestBody NotificationPatch dto) {
        Notification n = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Notification " + id + " not found"));
        if (dto.userId() != null) n.setUserId(dto.userId());
        if (dto.type() != null) n.setType(dto.type());
        if (dto.message() != null) n.setMessage(dto.message());
        if (dto.scheduledAt() != null) n.setScheduledAt(dto.scheduledAt());
        if (dto.status() != null) {
            applyStatusTransition(n, dto.status());
        }
        return NotificationView.of(repo.save(n));
    }

    @PatchMapping("/{id}/status")
    public NotificationView changeStatus(@PathVariable Long id,
                                         @Valid @RequestBody NotificationStatusChange dto) {
        Notification n = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Notification " + id + " not found"));
        applyStatusTransition(n, dto.status());
        return NotificationView.of(repo.save(n));
    }

    private void applyStatusTransition(Notification n, NotificationStatus next) {
        Set<NotificationStatus> allowed = switch (n.getStatus()) {
            case pending -> Set.of(NotificationStatus.sent, NotificationStatus.failed);
            case sent, failed -> Set.of();
        };
        if (!allowed.contains(next)) {
            throw new DataIntegrityViolationException(
                    "Недопустимый переход " + n.getStatus() + " -> " + next);
        }
        n.setStatus(next);
        if (next == NotificationStatus.sent) {
            n.setSentAt(LocalDateTime.now());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Notification " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}