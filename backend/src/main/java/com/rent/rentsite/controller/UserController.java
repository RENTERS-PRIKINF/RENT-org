package com.rent.rentsite.controller;

import com.rent.rentsite.entity.User;
import com.rent.rentsite.entity.enums.UserRole;
import com.rent.rentsite.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository repo;

    public UserController(UserRepository repo) {
        this.repo = repo;
    }

    public record UserCreate(
            @NotNull UserRole role,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 255) String fullName,
            @Size(max = 15) String phone) {}

    public record UserPatch(
            UserRole role,
            @Email @Size(max = 255) String email,
            @Size(max = 255) String fullName,
            @Size(max = 15) String phone) {}

    public record UserView(Long userId, UserRole role, String email,
                           String fullName, String phone, LocalDateTime createdAt) {
        static UserView of(User u) {
            return new UserView(u.getUserId(), u.getRole(), u.getEmail(),
                    u.getFullName(), u.getPhone(), u.getCreatedAt());
        }
    }

    @GetMapping
    public PageResponse<UserView> list(@RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size,
                                       @RequestParam(required = false) UserRole role,
                                       @RequestParam(required = false) String email) {
        var p = PageRequest.of(page, size);
        var r = role != null ? repo.findByRole(role, p)
                : email != null ? repo.findByEmail(email, p)
                : repo.findAll(p);
        return PageResponse.of(r.map(UserView::of));
    }

    @GetMapping("/{id}")
    public UserView get(@PathVariable Long id) {
        return UserView.of(repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("User " + id + " not found")));
    }

    @PostMapping
    public ResponseEntity<UserView> create(@Valid @RequestBody UserCreate dto) {
        if (repo.existsByEmail(dto.email())) {
            throw new org.springframework.dao.DataIntegrityViolationException(
                    "User with email " + dto.email() + " already exists");
        }
        User u = new User();
        u.setRole(dto.role());
        u.setEmail(dto.email());
        u.setFullName(dto.fullName());
        u.setPhone(dto.phone());
        return ResponseEntity.status(201).body(UserView.of(repo.save(u)));
    }

    @PutMapping("/{id}")
    public UserView replace(@PathVariable Long id, @Valid @RequestBody UserCreate dto) {
        User u = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("User " + id + " not found"));
        u.setRole(dto.role());
        u.setEmail(dto.email());
        u.setFullName(dto.fullName());
        u.setPhone(dto.phone());
        return UserView.of(repo.save(u));
    }

    @PatchMapping("/{id}")
    public UserView patch(@PathVariable Long id, @Valid @RequestBody UserPatch dto) {
        User u = repo.findById(id).orElseThrow(
                () -> new EntityNotFoundException("User " + id + " not found"));
        if (dto.role() != null) u.setRole(dto.role());
        if (dto.email() != null) u.setEmail(dto.email());
        if (dto.fullName() != null) u.setFullName(dto.fullName());
        if (dto.phone() != null) u.setPhone(dto.phone());
        return UserView.of(repo.save(u));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("User " + id + " not found");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}