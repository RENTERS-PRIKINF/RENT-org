package com.rent.rentsite.controller;

import com.rent.rentsite.entity.enums.UserRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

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

    // ЗАГЛУШКА: возвращает фиктивного пользователя, ничего не сохраняет.
    @PostMapping("/register")
    public ResponseEntity<UserPublic> register(@Valid @RequestBody RegisterRequest dto) {
        UserPublic stub = new UserPublic(
                1L,
                dto.role(),
                dto.email(),
                dto.fullName(),
                dto.phone());
        return ResponseEntity.status(201).body(stub);
    }

    // ЗАГЛУШКА: возвращает фиктивный токен, не проверяет пароль.
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest dto) {
        UserPublic stubUser = new UserPublic(
                1L,
                UserRole.landlord,
                dto.email(),
                "Иван Иванов",
                null);
        LoginResponse resp = new LoginResponse(
                "stub-token-not-a-real-jwt",
                LocalDateTime.now().plusHours(1),
                stubUser);
        return ResponseEntity.ok(resp);
    }
}