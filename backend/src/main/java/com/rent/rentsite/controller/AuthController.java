package com.rent.rentsite.controller;

import com.rent.rentsite.entity.User;
import com.rent.rentsite.entity.enums.UserRole;
import com.rent.rentsite.repository.UserRepository;
import com.rent.rentsite.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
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

    public AuthController(UserRepository userRepo,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public record RegisterRequest(
            @NotNull UserRole role,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank @Size(max = 255) String fullName,
            @Size(max = 15) String phone) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record UserPublic(Long userId, UserRole role, String email,
                             String fullName, String phone) {}

    public record LoginResponse(String token, LocalDateTime expiresAt, UserPublic user) {}

    @PostMapping("/register")
    public ResponseEntity<UserPublic> register(@Valid @RequestBody RegisterRequest dto) {
        if (userRepo.existsByEmail(dto.email())) {
            throw new DataIntegrityViolationException("Email already used: " + dto.email());
        }
        User u = new User();
        u.setRole(dto.role());
        u.setEmail(dto.email());
        u.setFullName(dto.fullName());
        u.setPhone(dto.phone());
        u.setPasswordHash(passwordEncoder.encode(dto.password()));
        User saved = userRepo.save(u);
        return ResponseEntity.status(201).body(new UserPublic(
                saved.getUserId(), saved.getRole(), saved.getEmail(),
                saved.getFullName(), saved.getPhone()));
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