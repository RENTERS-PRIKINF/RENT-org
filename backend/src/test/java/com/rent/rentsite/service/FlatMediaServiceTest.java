package com.rent.rentsite.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.rent.rentsite.entity.Flat;
import com.rent.rentsite.entity.FlatMedia;
import com.rent.rentsite.entity.Landlord;
import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.Tenant;
import com.rent.rentsite.entity.enums.MediaType;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

class FlatMediaServiceTest {

    private final FlatMediaRepository flatMediaRepository = mock(
        FlatMediaRepository.class
    );

    private final FlatRepository flatRepository = mock(FlatRepository.class);

    private final LandlordRepository landlordRepository = mock(
        LandlordRepository.class
    );

    private final TenantRepository tenantRepository = mock(
        TenantRepository.class
    );

    private final RentRepository rentRepository = mock(RentRepository.class);

    private final FlatMediaService flatMediaService = new FlatMediaService(
        flatMediaRepository,
        flatRepository,
        landlordRepository,
        tenantRepository,
        rentRepository
    );

    private static final String FILE_URL = "https://example.com/photo.jpg";

    private Flat flat;
    private Rent rent;

    @BeforeEach
    void setUp() {
        flat = new Flat();
        flat.setFlatId(1L);
        flat.setLandlordId(2L);

        Landlord landlord = new Landlord();
        landlord.setUserId(3L);

        Tenant tenant = new Tenant();
        tenant.setTenantId(4L);
        tenant.setUserId(5L);

        rent = new Rent();
        rent.setRentId(6L);
        rent.setFlatId(1L);
        rent.setTenantId(4L);
        rent.setStatus(RentStatus.active);
        rent.setStartAt(LocalDateTime.of(2026, 12, 1, 0, 0));
        rent.setEndAt(LocalDateTime.of(2027, 1, 1, 0, 0));

        when(flatRepository.findById(1L)).thenReturn(Optional.of(flat));

        when(landlordRepository.findById(2L)).thenReturn(Optional.of(landlord));

        when(tenantRepository.findByUserId(5L)).thenReturn(Optional.of(tenant));

        when(
            rentRepository.existsByFlatIdAndTenantIdAndStatus(
                1L,
                4L,
                RentStatus.active
            )
        ).thenReturn(true);

        when(rentRepository.findById(6L)).thenReturn(Optional.of(rent));

        when(flatMediaRepository.save(any(FlatMedia.class))).thenAnswer(
            invocation -> invocation.getArgument(0)
        );
    }

    private Authentication createAuthentication(Long userId, String role) {
        return new UsernamePasswordAuthenticationToken(
            String.valueOf(userId),
            null,
            List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
    }

    @Test
    void create_shouldSaveMedia_whenLandlordOwnsFlat() {
        Authentication authentication = createAuthentication(3L, "LANDLORD");

        FlatMedia result = flatMediaService.create(
            1L,
            FILE_URL,
            MediaType.picture,
            authentication
        );

        assertEquals(flat, result.getFlat());
        assertEquals(FILE_URL, result.getFileUrl());
        assertEquals(MediaType.picture, result.getMediaType());

        verify(flatMediaRepository).save(result);
    }

    @Test
    void create_shouldThrowException_whenLandlordDoesNotOwnFlat() {
        Authentication authentication = createAuthentication(10L, "LANDLORD");

        assertThrows(AccessDeniedException.class, () ->
            flatMediaService.create(
                1L,
                FILE_URL,
                MediaType.picture,
                authentication
            )
        );

        verify(flatMediaRepository, never()).save(any());
    }

    @Test
    void create_shouldSaveMedia_whenTenantHasActiveRent() {
        Authentication authentication = createAuthentication(5L, "TENANT");

        FlatMedia result = flatMediaService.create(
            1L,
            FILE_URL,
            MediaType.picture,
            authentication
        );

        assertEquals(flat, result.getFlat());
        assertEquals(FILE_URL, result.getFileUrl());

        verify(flatMediaRepository).save(result);
    }

    @Test
    void create_shouldThrowException_whenTenantHasNoActiveRent() {
        Authentication authentication = createAuthentication(5L, "TENANT");

        when(
            rentRepository.existsByFlatIdAndTenantIdAndStatus(
                1L,
                4L,
                RentStatus.active
            )
        ).thenReturn(false);

        assertThrows(AccessDeniedException.class, () ->
            flatMediaService.create(
                1L,
                FILE_URL,
                MediaType.picture,
                authentication
            )
        );

        verify(flatMediaRepository, never()).save(any());
    }

    @Test
    void create_shouldThrowException_whenTenantDoesNotExist() {
        Authentication authentication = createAuthentication(10L, "TENANT");

        assertThrows(AccessDeniedException.class, () ->
            flatMediaService.create(
                1L,
                FILE_URL,
                MediaType.picture,
                authentication
            )
        );

        verify(flatMediaRepository, never()).save(any());
    }

    @Test
    void create_shouldThrowException_whenFlatDoesNotExist() {
        Authentication authentication = createAuthentication(3L, "LANDLORD");

        assertThrows(EntityNotFoundException.class, () ->
            flatMediaService.create(
                999L,
                FILE_URL,
                MediaType.picture,
                authentication
            )
        );

        verify(flatMediaRepository, never()).save(any());
    }

    @Test
    void create_shouldThrowException_whenAuthenticationIsNull() {
        assertThrows(AccessDeniedException.class, () ->
            flatMediaService.create(1L, FILE_URL, MediaType.picture, null)
        );

        verify(flatMediaRepository, never()).save(any());
    }

    @Test
    void findByRentId_shouldReturnMediaForRentPeriod() {
        var pageable = PageRequest.of(0, 20);

        FlatMedia media = new FlatMedia();
        media.setFlat(flat);
        media.setFileUrl(FILE_URL);

        Page<FlatMedia> expected = new PageImpl<>(List.of(media), pageable, 1);

        when(
            flatMediaRepository.findByFlat_FlatIdAndCreatedAtBetween(
                1L,
                rent.getStartAt(),
                rent.getEndAt(),
                pageable
            )
        ).thenReturn(expected);

        Page<FlatMedia> result = flatMediaService.findByRentId(
            6L,
            null,
            pageable
        );

        assertEquals(expected, result);

        verify(flatMediaRepository).findByFlat_FlatIdAndCreatedAtBetween(
            1L,
            rent.getStartAt(),
            rent.getEndAt(),
            pageable
        );
    }

    @Test
    void findByRentId_shouldThrowException_whenRentDoesNotExist() {
        var pageable = PageRequest.of(0, 20);

        assertThrows(EntityNotFoundException.class, () ->
            flatMediaService.findByRentId(999L, null, pageable)
        );
    }

    @Test
    void findByRentId_shouldThrowException_whenFlatDoesNotMatchRent() {
        var pageable = PageRequest.of(0, 20);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> flatMediaService.findByRentId(6L, 999L, pageable)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(flatMediaRepository);
    }
}
