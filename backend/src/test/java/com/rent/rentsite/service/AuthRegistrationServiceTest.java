package com.rent.rentsite.service;

import com.rent.rentsite.entity.Tenant;
import com.rent.rentsite.entity.User;
import com.rent.rentsite.entity.enums.UserRole;
import com.rent.rentsite.repository.TenantRepository;
import com.rent.rentsite.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class AuthRegistrationServiceTest {

    private final UserRepository userRepository =
            mock(UserRepository.class);

    private final TenantRepository tenantRepository =
            mock(TenantRepository.class);

    private final PasswordEncoder passwordEncoder =
            mock(PasswordEncoder.class);

    private final RentInvitationService rentInvitationService =
            mock(RentInvitationService.class);

    private final AuthRegistrationService service =
            new AuthRegistrationService(
                    userRepository,
                    tenantRepository,
                    passwordEncoder,
                    rentInvitationService
            );

    private static final String EMAIL = "test@example.com";
    private static final String PASSWORD = "TestPassword123";
    private static final String CODE = "AAAAAAAAAAAAAAAAAAAAAA";

    private void prepareUserRegistration() {
        when(passwordEncoder.encode(PASSWORD))
                .thenReturn("password_hash");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setUserId(1L);
                    return user;
                });
    }

    @Test
    void register_shouldRegisterLandlordWithoutInvitation() {
        prepareUserRegistration();

        User user = service.register(
                UserRole.landlord,
                EMAIL,
                PASSWORD,
                "Test User",
                null,
                null
        );

        assertEquals(UserRole.landlord, user.getRole());
        assertEquals(EMAIL, user.getEmail());
        assertEquals("password_hash", user.getPasswordHash());

        verify(userRepository).save(any(User.class));

        verifyNoInteractions(
                tenantRepository,
                rentInvitationService
        );
    }

    @Test
    void register_shouldRegisterTenantWithInvitation() {
        prepareUserRegistration();

        when(tenantRepository.save(any(Tenant.class)))
                .thenAnswer(invocation -> {
                    Tenant tenant = invocation.getArgument(0);
                    tenant.setTenantId(2L);
                    return tenant;
                });

        User user = service.register(
                UserRole.tenant,
                EMAIL,
                PASSWORD,
                "Test Tenant",
                null,
                CODE
        );

        assertEquals(UserRole.tenant, user.getRole());

        verify(tenantRepository).save(any(Tenant.class));

        verify(rentInvitationService)
                .acceptForNewTenant(CODE, 2L);
    }

    @Test
    void register_shouldRejectTenantWithoutInvitation() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.register(
                        UserRole.tenant,
                        EMAIL,
                        PASSWORD,
                        "Test Tenant",
                        null,
                        null
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verify(userRepository, never()).save(any(User.class));

        verifyNoInteractions(
                tenantRepository,
                rentInvitationService
        );
    }

    @Test
    void register_shouldRejectLandlordWithInvitation() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.register(
                        UserRole.landlord,
                        EMAIL,
                        PASSWORD,
                        "Test Landlord",
                        null,
                        CODE
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_shouldRejectDuplicateEmail() {
        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.register(
                        UserRole.landlord,
                        EMAIL,
                        PASSWORD,
                        "Test User",
                        null,
                        null
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }
}