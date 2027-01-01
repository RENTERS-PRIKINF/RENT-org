package com.rent.rentsite.service;

import com.rent.rentsite.entity.*;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyString;

class RentInvitationServiceTest {

    private final RentRepository rentRepository =
            mock(RentRepository.class);

    private final FlatRepository flatRepository =
            mock(FlatRepository.class);

    private final LandlordRepository landlordRepository =
            mock(LandlordRepository.class);

    private final TenantRepository tenantRepository =
            mock(TenantRepository.class);

    private final UserRepository userRepository =
            mock(UserRepository.class);

    private final RentInvitationService service =
            new RentInvitationService(
                    rentRepository,
                    flatRepository,
                    landlordRepository,
                    tenantRepository,
                    userRepository
            );

    private static final String CODE = "AAAAAAAAAAAAAAAAAAAAAA";

    private Rent rent;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        rent = new Rent();
        rent.setRentId(1L);
        rent.setFlatId(2L);
        rent.setStatus(RentStatus.pending);

        Flat flat = new Flat();
        flat.setFlatId(2L);
        flat.setLandlordId(3L);

        Landlord landlord = new Landlord();
        landlord.setLandlordId(3L);
        landlord.setUserId(4L);

        authentication = new UsernamePasswordAuthenticationToken(
                "4",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_LANDLORD"))
        );

        when(rentRepository.findForUpdateByRentId(1L))
                .thenReturn(Optional.of(rent));

        when(flatRepository.findById(2L))
                .thenReturn(Optional.of(flat));

        when(landlordRepository.findById(3L))
                .thenReturn(Optional.of(landlord));

        when(rentRepository.save(rent))
                .thenReturn(rent);
    }

    @Test
    void issue_shouldGenerateInvitation() {
        var invitation = service.issue(1L, authentication);

        assertEquals(22, invitation.code().length());
        assertNotNull(rent.getInviteCodeHash());
        assertEquals(64, rent.getInviteCodeHash().length());

        assertNotEquals(
                invitation.code(),
                rent.getInviteCodeHash()
        );

        assertTrue(
                rent.getInviteExpiresAt().isAfter(Instant.now())
        );

        assertEquals(
                rent.getInviteExpiresAt(),
                invitation.expiresAt()
        );

        assertNull(rent.getTenantId());

        verify(rentRepository).save(rent);
    }

    @Test
    void issue_shouldReplacePreviousInvitation() {
        service.issue(1L, authentication);

        String previousHash = rent.getInviteCodeHash();

        service.issue(1L, authentication);

        assertNotEquals(
                previousHash,
                rent.getInviteCodeHash()
        );

        verify(rentRepository, times(2)).save(rent);
    }

    @Test
    void revoke_shouldClearInvitation() {
        rent.setInviteCodeHash("a".repeat(64));
        rent.setInviteExpiresAt(Instant.now().plusSeconds(3600));

        service.revoke(1L, authentication);

        assertNull(rent.getInviteCodeHash());
        assertNull(rent.getInviteExpiresAt());

        verify(rentRepository).save(rent);
    }

    @Test
    void acceptForNewTenant_shouldAssignTenant() {
        rent.setInviteCodeHash("a".repeat(64));
        rent.setInviteExpiresAt(Instant.now().plusSeconds(3600));

        when(rentRepository.findForUpdateByInviteCodeHash(anyString()))
                .thenReturn(Optional.of(rent));

        when(tenantRepository.existsById(5L))
                .thenReturn(true);

        service.acceptForNewTenant(CODE, 5L);

        assertEquals(5L, rent.getTenantId());
        assertEquals(RentStatus.pending, rent.getStatus());
        assertNull(rent.getInviteCodeHash());
        assertNull(rent.getInviteExpiresAt());

        verify(rentRepository).save(rent);
    }

    @Test
    void acceptForNewTenant_shouldRejectExpiredInvitation() {
        rent.setInviteCodeHash("a".repeat(64));
        rent.setInviteExpiresAt(Instant.now().minusSeconds(60));

        when(rentRepository.findForUpdateByInviteCodeHash(anyString()))
                .thenReturn(Optional.of(rent));

        when(tenantRepository.existsById(5L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.acceptForNewTenant(CODE, 5L)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertNull(rent.getTenantId());

        verify(rentRepository, never()).save(rent);
    }

    @Test
    void acceptForNewTenant_shouldRejectUnknownInvitation() {
        when(rentRepository.findForUpdateByInviteCodeHash(anyString()))
                .thenReturn(Optional.empty());

        when(tenantRepository.existsById(5L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.acceptForNewTenant(CODE, 5L)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verify(rentRepository, never()).save(rent);
    }
}