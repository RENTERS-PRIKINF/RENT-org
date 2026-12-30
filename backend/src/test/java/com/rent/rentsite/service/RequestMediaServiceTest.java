package com.rent.rentsite.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.rent.rentsite.entity.*;
import com.rent.rentsite.entity.enums.MediaType;
import com.rent.rentsite.entity.enums.RequestStatus;
import com.rent.rentsite.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RequestMediaServiceTest {

    @Mock
    private RequestMediaRepository requestMediaRepository;

    @Mock
    private RequestRepository requestRepository;

    @Mock
    private FlatRepository flatRepository;

    @Mock
    private LandlordRepository landlordRepository;

    @Mock
    private TenantRepository tenantRepository;

    @InjectMocks
    private RequestMediaService service;

    private static final String FILE_URL = "https://example.com/photo.jpg";

    private Authentication auth(Long userId, String role) {
        return new UsernamePasswordAuthenticationToken(
            userId.toString(),
            null,
            List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
    }

    private Request request(RequestStatus status) {
        Request request = new Request();
        request.setRequestId(1L);
        request.setFlatId(6L);
        request.setTenantId(4L);
        request.setStatus(status);
        return request;
    }

    private RequestMedia media() {
        RequestMedia media = new RequestMedia();
        media.setMediaId(1L);
        media.setRequestId(1L);
        media.setFileUrl(FILE_URL);
        media.setMediaType(MediaType.picture);
        return media;
    }

    private void mockLandlord() {
        Flat flat = new Flat();
        flat.setFlatId(6L);
        flat.setLandlordId(3L);

        Landlord landlord = new Landlord();
        landlord.setLandlordId(3L);
        landlord.setUserId(8L);

        when(flatRepository.findById(6L)).thenReturn(Optional.of(flat));

        when(landlordRepository.findById(3L)).thenReturn(Optional.of(landlord));
    }

    private void mockTenant() {
        Tenant tenant = new Tenant();
        tenant.setTenantId(4L);
        tenant.setUserId(9L);

        when(tenantRepository.findById(4L)).thenReturn(Optional.of(tenant));
    }

    @ParameterizedTest
    @EnumSource(value = RequestStatus.class, names = { "new_", "pending" })
    void create_shouldAllowTenant_whenRequestIsOpen(RequestStatus status) {
        mockTenant();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(status))
        );

        when(requestMediaRepository.save(any(RequestMedia.class))).thenAnswer(
            invocation -> invocation.getArgument(0)
        );

        RequestMedia result = service.create(
            1L,
            FILE_URL,
            MediaType.picture,
            auth(9L, "TENANT")
        );

        assertEquals(1L, result.getRequestId());
        assertEquals(FILE_URL, result.getFileUrl());
        assertEquals(MediaType.picture, result.getMediaType());

        verify(requestMediaRepository).save(result);
    }

    @Test
    void create_shouldAllowLandlord_whenRequestBelongsToHim() {
        mockLandlord();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        when(requestMediaRepository.save(any(RequestMedia.class))).thenAnswer(
            invocation -> invocation.getArgument(0)
        );

        RequestMedia result = service.create(
            1L,
            FILE_URL,
            MediaType.picture,
            auth(8L, "LANDLORD")
        );

        assertEquals(1L, result.getRequestId());

        verify(requestMediaRepository).save(result);
    }

    @Test
    void create_shouldRejectForeignLandlord() {
        mockLandlord();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        assertThrows(AccessDeniedException.class, () ->
            service.create(
                1L,
                FILE_URL,
                MediaType.picture,
                auth(10L, "LANDLORD")
            )
        );

        verify(requestMediaRepository, never()).save(any());
    }

    @Test
    void create_shouldRejectForeignTenant() {
        mockTenant();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        assertThrows(AccessDeniedException.class, () ->
            service.create(1L, FILE_URL, MediaType.picture, auth(11L, "TENANT"))
        );

        verify(requestMediaRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = RequestStatus.class, names = { "done", "rejected" })
    void create_shouldRejectClosedRequest(RequestStatus status) {
        mockTenant();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(status))
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () ->
                service.create(
                    1L,
                    FILE_URL,
                    MediaType.picture,
                    auth(9L, "TENANT")
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(requestMediaRepository, never()).save(any());
    }

    @Test
    void create_shouldRejectMissingRequest() {
        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.empty()
        );

        assertThrows(EntityNotFoundException.class, () ->
            service.create(1L, FILE_URL, MediaType.picture, auth(9L, "TENANT"))
        );
    }

    @Test
    void create_shouldRejectBlankFileUrl() {
        mockTenant();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(1L, " ", MediaType.picture, auth(9L, "TENANT"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(requestMediaRepository, never()).save(any());
    }

    @Test
    void create_shouldRejectMissingMediaType() {
        mockTenant();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(1L, FILE_URL, null, auth(9L, "TENANT"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(requestMediaRepository, never()).save(any());
    }

    @Test
    void get_shouldAllowTenant_whenRequestIsClosed() {
        mockTenant();

        RequestMedia media = media();

        when(requestMediaRepository.findById(1L)).thenReturn(
            Optional.of(media)
        );

        when(requestRepository.findById(1L)).thenReturn(
            Optional.of(request(RequestStatus.done))
        );

        assertSame(media, service.get(1L, auth(9L, "TENANT")));
    }

    @Test
    void get_shouldRejectForeignLandlord() {
        mockLandlord();

        when(requestMediaRepository.findById(1L)).thenReturn(
            Optional.of(media())
        );

        when(requestRepository.findById(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        assertThrows(AccessDeniedException.class, () ->
            service.get(1L, auth(10L, "LANDLORD"))
        );
    }

    @Test
    void get_shouldRejectMissingMedia() {
        when(requestMediaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
            service.get(1L, auth(9L, "TENANT"))
        );
    }

    @Test
    void findByRequestId_shouldReturnMedia() {
        mockTenant();

        var pageable = PageRequest.of(0, 20);

        when(requestRepository.findById(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        when(requestMediaRepository.findByRequestId(1L, pageable)).thenReturn(
            Page.empty(pageable)
        );

        var result = service.findByRequestId(1L, pageable, auth(9L, "TENANT"));

        assertTrue(result.isEmpty());

        verify(requestMediaRepository).findByRequestId(1L, pageable);
    }

    @Test
    void delete_shouldAllowLandlord_whenRequestIsOpen() {
        mockLandlord();

        RequestMedia media = media();

        when(requestMediaRepository.findById(1L)).thenReturn(
            Optional.of(media)
        );

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.pending))
        );

        service.delete(1L, auth(8L, "LANDLORD"));

        verify(requestMediaRepository).delete(media);
    }

    @Test
    void delete_shouldRejectTenant() {
        when(requestMediaRepository.findById(1L)).thenReturn(
            Optional.of(media())
        );

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        assertThrows(AccessDeniedException.class, () ->
            service.delete(1L, auth(9L, "TENANT"))
        );

        verify(requestMediaRepository, never()).delete(any());
    }

    @ParameterizedTest
    @EnumSource(value = RequestStatus.class, names = { "done", "rejected" })
    void delete_shouldRejectClosedRequest(RequestStatus status) {
        mockLandlord();

        when(requestMediaRepository.findById(1L)).thenReturn(
            Optional.of(media())
        );

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(status))
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.delete(1L, auth(8L, "LANDLORD"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(requestMediaRepository, never()).delete(any());
    }
}
