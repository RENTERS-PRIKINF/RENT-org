package com.rent.rentsite.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.rent.rentsite.entity.*;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.entity.enums.RequestStatus;
import com.rent.rentsite.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RequestServiceTest {

    @Mock
    private RequestRepository requestRepository;

    @Mock
    private FlatRepository flatRepository;

    @Mock
    private LandlordRepository landlordRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private RentRepository rentRepository;

    @InjectMocks
    private RequestService service;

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
        request.setDescription("Необходимо выполнить ремонт");
        request.setStatus(status);
        return request;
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

    private void mockActiveRent() {
        when(
            rentRepository.existsByFlatIdAndTenantIdAndStatus(
                6L,
                4L,
                RentStatus.active
            )
        ).thenReturn(true);
    }

    private void mockSave() {
        when(requestRepository.save(any(Request.class))).thenAnswer(
            invocation -> invocation.getArgument(0)
        );
    }

    @Test
    void create_shouldAllowTenant_whenRentIsActive() {
        mockTenant();
        mockActiveRent();
        mockSave();

        Request result = service.create(
            6L,
            4L,
            "Протекает кран",
            auth(9L, "TENANT")
        );

        assertEquals(6L, result.getFlatId());
        assertEquals(4L, result.getTenantId());
        assertEquals(RequestStatus.new_, result.getStatus());
        assertEquals("Протекает кран", result.getDescription());

        verify(requestRepository).save(result);
    }

    @Test
    void create_shouldAllowLandlord_whenRentIsActive() {
        mockLandlord();
        mockActiveRent();
        mockSave();

        Request result = service.create(
            6L,
            4L,
            "Необходим ремонт",
            auth(8L, "LANDLORD")
        );

        assertEquals(RequestStatus.new_, result.getStatus());

        verify(requestRepository).save(result);
    }

    @Test
    void create_shouldRejectForeignTenant() {
        mockTenant();

        assertThrows(AccessDeniedException.class, () ->
            service.create(6L, 4L, "Необходим ремонт", auth(11L, "TENANT"))
        );

        verify(requestRepository, never()).save(any());
    }

    @Test
    void create_shouldRejectForeignLandlord() {
        mockLandlord();

        assertThrows(AccessDeniedException.class, () ->
            service.create(6L, 4L, "Необходим ремонт", auth(10L, "LANDLORD"))
        );

        verify(requestRepository, never()).save(any());
    }

    @Test
    void create_shouldRejectInactiveRent() {
        mockTenant();

        when(
            rentRepository.existsByFlatIdAndTenantIdAndStatus(
                6L,
                4L,
                RentStatus.active
            )
        ).thenReturn(false);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(6L, 4L, "Необходим ремонт", auth(9L, "TENANT"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(requestRepository, never()).save(any());
    }

    @Test
    void create_shouldRejectBlankDescription() {
        mockTenant();
        mockActiveRent();

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(6L, 4L, " ", auth(9L, "TENANT"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(requestRepository, never()).save(any());
    }

    @Test
    void get_shouldReturnOwnRequest() {
        mockTenant();

        Request request = request(RequestStatus.new_);

        when(requestRepository.findById(1L)).thenReturn(Optional.of(request));

        assertSame(request, service.get(1L, auth(9L, "TENANT")));
    }

    @Test
    void get_shouldRejectForeignRequest() {
        mockTenant();

        when(requestRepository.findById(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        assertThrows(AccessDeniedException.class, () ->
            service.get(1L, auth(11L, "TENANT"))
        );
    }

    @Test
    void get_shouldRejectMissingRequest() {
        when(requestRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
            service.get(1L, auth(9L, "TENANT"))
        );
    }

    @Test
    void list_shouldUseSpecification() {
        var pageable = PageRequest.of(0, 20);

        when(
            requestRepository.findAll(
                ArgumentMatchers.<Specification<Request>>any(),
                eq(pageable)
            )
        ).thenReturn(Page.empty(pageable));

        var result = service.list(6L, null, null, pageable, auth(9L, "TENANT"));

        assertTrue(result.isEmpty());

        verify(requestRepository).findAll(
            ArgumentMatchers.<Specification<Request>>any(),
            eq(pageable)
        );
    }

    @Test
    void update_shouldChangeDescription() {
        mockLandlord();
        mockSave();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        Request result = service.update(
            1L,
            null,
            null,
            "Новое описание",
            null,
            auth(8L, "LANDLORD")
        );

        assertEquals("Новое описание", result.getDescription());
    }

    @Test
    void update_shouldRejectFlatModification() {
        mockLandlord();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.update(1L, 5L, null, null, null, auth(8L, "LANDLORD"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(requestRepository, never()).save(any());
    }

    @Test
    void update_shouldRejectTenantModification() {
        mockLandlord();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.update(1L, null, 1L, null, null, auth(8L, "LANDLORD"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(requestRepository, never()).save(any());
    }

    @Test
    void changeStatus_shouldAllowNewToPending() {
        mockLandlord();
        mockSave();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        Request result = service.changeStatus(
            1L,
            RequestStatus.pending,
            auth(8L, "LANDLORD")
        );

        assertEquals(RequestStatus.pending, result.getStatus());
        assertNull(result.getResolvedAt());
    }

    @ParameterizedTest
    @EnumSource(value = RequestStatus.class, names = { "done", "rejected" })
    void changeStatus_shouldSetResolvedAt(RequestStatus status) {
        mockLandlord();
        mockSave();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.pending))
        );

        Request result = service.changeStatus(1L, status, auth(8L, "LANDLORD"));

        assertEquals(status, result.getStatus());
        assertNotNull(result.getResolvedAt());
    }

    @Test
    void changeStatus_shouldRejectInvalidTransition() {
        mockLandlord();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () ->
                service.changeStatus(
                    1L,
                    RequestStatus.done,
                    auth(8L, "LANDLORD")
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(requestRepository, never()).save(any());
    }

    @Test
    void changeStatus_shouldRejectTenant() {
        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(RequestStatus.new_))
        );

        assertThrows(AccessDeniedException.class, () ->
            service.changeStatus(1L, RequestStatus.pending, auth(9L, "TENANT"))
        );

        verify(requestRepository, never()).save(any());
    }

    @Test
    void delete_shouldAllowLandlord_whenRequestIsOpen() {
        mockLandlord();

        Request request = request(RequestStatus.new_);

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request)
        );

        service.delete(1L, auth(8L, "LANDLORD"));

        verify(requestRepository).delete(request);
    }

    @ParameterizedTest
    @EnumSource(value = RequestStatus.class, names = { "done", "rejected" })
    void delete_shouldRejectClosedRequest(RequestStatus status) {
        mockLandlord();

        when(requestRepository.findForUpdateByRequestId(1L)).thenReturn(
            Optional.of(request(status))
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.delete(1L, auth(8L, "LANDLORD"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(requestRepository, never()).delete(any(Request.class));
    }
}
