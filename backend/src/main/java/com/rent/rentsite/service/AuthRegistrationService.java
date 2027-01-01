package com.rent.rentsite.service;

import com.rent.rentsite.entity.Tenant;
import com.rent.rentsite.entity.User;
import com.rent.rentsite.entity.enums.UserRole;
import com.rent.rentsite.repository.TenantRepository;
import com.rent.rentsite.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthRegistrationService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final RentInvitationService rentInvitationService;

    public AuthRegistrationService(
            UserRepository userRepository,
            TenantRepository tenantRepository,
            PasswordEncoder passwordEncoder,
            RentInvitationService rentInvitationService
    ) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.rentInvitationService = rentInvitationService;
    }

    @Transactional
    public User register(
            UserRole role,
            String email,
            String password,
            String fullName,
            String phone,
            String inviteCode
    ) {
        if (role == UserRole.tenant
                && (inviteCode == null || inviteCode.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Для регистрации арендатора необходим код приглашения"
            );
        }

        if (role == UserRole.landlord && inviteCode != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Код приглашения предназначен только для арендаторов"
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw new DataIntegrityViolationException(
                    "Email already used: " + email
            );
        }

        User user = new User();

        user.setRole(role);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(password));

        User savedUser = userRepository.save(user);

        if (role == UserRole.tenant) {
            Tenant tenant = new Tenant();
            tenant.setUserId(savedUser.getUserId());

            Tenant savedTenant = tenantRepository.save(tenant);

            rentInvitationService.acceptForNewTenant(
                    inviteCode,
                    savedTenant.getTenantId()
            );
        }

        return savedUser;
    }
}