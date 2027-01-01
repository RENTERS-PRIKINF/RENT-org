package com.rent.rentsite.controller;

import com.rent.rentsite.entity.User;
import com.rent.rentsite.entity.enums.UserRole;
import com.rent.rentsite.repository.UserRepository;
import com.rent.rentsite.security.JwtService;
import com.rent.rentsite.service.AuthRegistrationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthRegistrationService authRegistrationService;

    public AuthController(
        UserRepository userRepo,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        AuthRegistrationService authRegistrationService
    ) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authRegistrationService = authRegistrationService;
    }

    public record RegisterRequest(
        @NotNull UserRole role,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotBlank @Size(max = 255) String fullName,
        @Size(max = 15) String phone,
        @Size(min = 22, max = 22) String inviteCode
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record UserPublic(Long userId, UserRole role, String email,
                             String fullName, String phone) {}

    public record LoginResponse(String token, LocalDateTime expiresAt, UserPublic user) {}

    @PostMapping("/register")
    public ResponseEntity<UserPublic> register(
            @Valid @RequestBody RegisterRequest dto
    ) {
        User saved = authRegistrationService.register(
                dto.role(),
                dto.email(),
                dto.password(),
                dto.fullName(),
                dto.phone(),
                dto.inviteCode()
        );

        return ResponseEntity.status(201).body(new UserPublic(
                saved.getUserId(),
                saved.getRole(),
                saved.getEmail(),
                saved.getFullName(),
                saved.getPhone()
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest dto) {
        User u = userRepo.findByEmail(dto.email()).orElse(null);
        if (u == null || !passwordEncoder.matches(dto.password(), u.getPasswordHash())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        String token = jwtService.generate(u.getUserId(), u.getEmail(), u.getRole().name());
        UserPublic up = new UserPublic(u.getUserId(), u.getRole(), u.getEmail(),
                u.getFullName(), u.getPhone());
        return ResponseEntity.ok(new LoginResponse(token, jwtService.expiresAt(), up));
    }
}