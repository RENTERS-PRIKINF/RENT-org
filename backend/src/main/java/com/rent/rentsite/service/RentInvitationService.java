package com.rent.rentsite.service;

import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.Tenant;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.entity.enums.UserRole;
import com.rent.rentsite.repository.*;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RentInvitationService {

    private static final Duration INVITATION_TTL =
            Duration.ofHours(24);

    private final SecureRandom secureRandom = new SecureRandom();

    private final RentRepository rentRepository;
    private final FlatRepository flatRepository;
    private final LandlordRepository landlordRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;

    public RentInvitationService(
            RentRepository rentRepository,
            FlatRepository flatRepository,
            LandlordRepository landlordRepository,
            TenantRepository tenantRepository,
            UserRepository userRepository
    ) {
        this.rentRepository = rentRepository;
        this.flatRepository = flatRepository;
        this.landlordRepository = landlordRepository;
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
    }

    public record Invitation(
            String code,
            Instant expiresAt
    ) {}

    @Transactional
    public Invitation issue(
            Long rentId,
            Authentication authentication
    ) {
        Rent rent = findRentForUpdate(rentId);

        checkLandlordAccess(rent, authentication);
        checkInvitationAllowed(rent);

        String code = generateCode();
        Instant expiresAt = Instant.now().plus(INVITATION_TTL);

        rent.setInviteCodeHash(hashCode(code));
        rent.setInviteExpiresAt(expiresAt);

        rentRepository.save(rent);

        return new Invitation(code, expiresAt);
    }

    @Transactional
    public void revoke(
            Long rentId,
            Authentication authentication
    ) {
        Rent rent = findRentForUpdate(rentId);

        checkLandlordAccess(rent, authentication);
        checkInvitationAllowed(rent);

        clearInvitation(rent);

        rentRepository.save(rent);
    }

    @Transactional
    public Rent accept(
            String code,
            Authentication authentication
    ) {
        Long userId = getUserId(authentication);

        if (!hasRole(authentication, "TENANT")) {
            throw new AccessDeniedException(
                    "Принимать приглашение может только арендатор"
            );
        }

        var user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "User " + userId + " not found"
                ));

        if (user.getRole() != UserRole.tenant) {
            throw new AccessDeniedException(
                    "Пользователь не является арендатором"
            );
        }

        Rent rent = findValidInvitation(code);

        Tenant tenant = tenantRepository.findByUserId(userId)
                .orElseGet(() -> {
                    Tenant newTenant = new Tenant();
                    newTenant.setUserId(userId);
                    return tenantRepository.save(newTenant);
                });

        return attachTenant(rent, tenant.getTenantId());
    }

    @Transactional
    public Rent acceptForNewTenant(
            String code,
            Long tenantId
    ) {
        Rent rent = findValidInvitation(code);

        if (!tenantRepository.existsById(tenantId)) {
            throw new EntityNotFoundException(
                    "Tenant " + tenantId + " not found"
            );
        }

        return attachTenant(rent, tenantId);
    }

    private Rent attachTenant(Rent rent, Long tenantId) {
        rent.setTenantId(tenantId);

        clearInvitation(rent);

        return rentRepository.save(rent);
    }

    private Rent findValidInvitation(String code) {
        if (code == null || code.isBlank()) {
            throw invalidInvitation();
        }

        Rent rent = rentRepository
                .findForUpdateByInviteCodeHash(hashCode(code))
                .orElseThrow(this::invalidInvitation);

        if (rent.getStatus() != RentStatus.pending
                || rent.getTenantId() != null
                || rent.getInviteExpiresAt() == null
                || !rent.getInviteExpiresAt().isAfter(Instant.now())) {
            throw invalidInvitation();
        }

        return rent;
    }

    private void checkInvitationAllowed(Rent rent) {
        if (rent.getStatus() != RentStatus.pending
                || rent.getTenantId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Приглашение доступно только для ожидающей аренды без арендатора"
            );
        }
    }

    private void clearInvitation(Rent rent) {
        rent.setInviteCodeHash(null);
        rent.setInviteExpiresAt(null);
    }

    private String generateCode() {
        byte[] bytes = new byte[16];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hashCode(String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    code.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "Алгоритм SHA-256 недоступен",
                    ex
            );
        }
    }

    private ResponseStatusException invalidInvitation() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Недействительный или просроченный код приглашения"
        );
    }

    private Rent findRentForUpdate(Long rentId) {
        return rentRepository.findForUpdateByRentId(rentId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Rent " + rentId + " not found"
                ));
    }

    private void checkLandlordAccess(
            Rent rent,
            Authentication authentication
    ) {
        Long userId = getUserId(authentication);

        if (!hasRole(authentication, "LANDLORD")) {
            throw new AccessDeniedException(
                    "Управлять приглашениями может только арендодатель"
            );
        }

        boolean ownsRent = flatRepository
                .findById(rent.getFlatId())
                .flatMap(flat -> landlordRepository.findById(
                        flat.getLandlordId()
                ))
                .map(landlord -> userId.equals(landlord.getUserId()))
                .orElse(false);

        if (!ownsRent) {
            throw new AccessDeniedException(
                    "Аренда не относится к объектам арендодателя"
            );
        }
    }

    private Long getUserId(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Требуется аутентификация"
            );
        }

        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException(
                    "Некорректный идентификатор пользователя"
            );
        }
    }

    private boolean hasRole(
            Authentication authentication,
            String role
    ) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority()
                        .equals("ROLE_" + role));
    }
}