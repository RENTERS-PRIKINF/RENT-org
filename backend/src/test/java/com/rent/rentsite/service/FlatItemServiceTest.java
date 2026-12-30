package com.rent.rentsite.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.rent.rentsite.entity.*;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class FlatItemServiceTest {

    @Mock
    private FlatItemRepository itemRepository;

    @Mock
    private FlatRepository flatRepository;

    @Mock
    private LandlordRepository landlordRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private RentRepository rentRepository;

    @InjectMocks
    private FlatItemService service;

    private FlatItem item;
    private Flat flat;
    private Landlord landlord;
    private Tenant tenant;

    private Authentication landlordAuth;
    private Authentication tenantAuth;

    @BeforeEach
    void setUp() {
        flat = new Flat();
        flat.setFlatId(1L);
        flat.setLandlordId(2L);

        landlord = new Landlord();
        landlord.setLandlordId(2L);
        landlord.setUserId(3L);

        tenant = new Tenant();
        tenant.setTenantId(4L);
        tenant.setUserId(5L);

        item = new FlatItem();
        item.setItemId(6L);
        item.setFlatId(1L);
        item.setName("Диван");
        item.setQuantity(1);
        item.setCondition("Хорошее состояние");
        item.setPhotoUrl("https://example.com/sofa.jpg");
        item.setDescription("Угловой диван");
        item.setReplacementRequired(false);

        landlordAuth = new UsernamePasswordAuthenticationToken(
            "3",
            null,
            List.of(new SimpleGrantedAuthority("ROLE_LANDLORD"))
        );

        tenantAuth = new UsernamePasswordAuthenticationToken(
            "5",
            null,
            List.of(new SimpleGrantedAuthority("ROLE_TENANT"))
        );
    }

    private void mockLandlordAccess() {
        when(flatRepository.findById(1L)).thenReturn(Optional.of(flat));

        when(landlordRepository.findById(2L)).thenReturn(Optional.of(landlord));
    }

    private void mockTenantAccess(boolean activeRent) {
        when(flatRepository.findById(1L)).thenReturn(Optional.of(flat));

        when(tenantRepository.findByUserId(5L)).thenReturn(Optional.of(tenant));

        when(
            rentRepository.existsByFlatIdAndTenantIdAndStatus(
                1L,
                4L,
                RentStatus.active
            )
        ).thenReturn(activeRent);
    }

    private void mockItem() {
        when(itemRepository.findById(6L)).thenReturn(Optional.of(item));
    }

    private void mockSave() {
        when(itemRepository.save(any(FlatItem.class))).thenAnswer(invocation ->
            invocation.getArgument(0)
        );
    }

    @Test
    void shouldCreateItem() {
        mockLandlordAccess();
        mockSave();

        FlatItem result = service.create(item, landlordAuth);

        assertNull(result.getItemId());
        assertEquals(1L, result.getFlatId());
        assertEquals("Диван", result.getName());
        assertEquals(1, result.getQuantity());
        assertEquals("Хорошее состояние", result.getCondition());

        verify(itemRepository).save(item);
    }

    @Test
    void shouldSetDefaultReplacementRequired() {
        mockLandlordAccess();
        mockSave();

        item.setReplacementRequired(null);

        FlatItem result = service.create(item, landlordAuth);

        assertFalse(result.getReplacementRequired());

        verify(itemRepository).save(item);
    }

    @Test
    void shouldReturnItemsForLandlord() {
        mockLandlordAccess();

        PageRequest pageable = PageRequest.of(0, 20);

        when(itemRepository.findByFlatId(1L, pageable)).thenReturn(
            new PageImpl<>(List.of(item))
        );

        Page<FlatItem> result = service.findByFlatId(
            1L,
            pageable,
            landlordAuth
        );

        assertEquals(1, result.getTotalElements());
        assertEquals(item, result.getContent().get(0));
    }

    @Test
    void shouldReturnItemById() {
        mockLandlordAccess();
        mockItem();

        FlatItem result = service.get(6L, landlordAuth);

        assertEquals(item, result);
    }

    @Test
    void shouldReturnItemsForActiveTenant() {
        mockTenantAccess(true);

        PageRequest pageable = PageRequest.of(0, 20);

        when(itemRepository.findByFlatId(1L, pageable)).thenReturn(
            new PageImpl<>(List.of(item))
        );

        Page<FlatItem> result = service.findByFlatId(1L, pageable, tenantAuth);

        assertEquals(1, result.getTotalElements());
        assertEquals(item, result.getContent().get(0));
    }

    @Test
    void shouldReturnItemForActiveTenant() {
        mockTenantAccess(true);
        mockItem();

        FlatItem result = service.get(6L, tenantAuth);

        assertEquals(item, result);
    }

    @Test
    void shouldRejectTenantWithoutActiveRent() {
        mockTenantAccess(false);

        assertThrows(AccessDeniedException.class, () ->
            service.findByFlatId(1L, PageRequest.of(0, 20), tenantAuth)
        );

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldRejectItemCreationByTenant() {
        when(flatRepository.findById(1L)).thenReturn(Optional.of(flat));

        assertThrows(AccessDeniedException.class, () ->
            service.create(item, tenantAuth)
        );

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldRejectItemModificationByTenant() {
        mockItem();

        when(flatRepository.findById(1L)).thenReturn(Optional.of(flat));

        FlatItem data = new FlatItem();
        data.setQuantity(2);

        assertThrows(AccessDeniedException.class, () ->
            service.patch(6L, data, tenantAuth)
        );

        assertEquals(1, item.getQuantity());

        verify(itemRepository, never()).save(any());
    }

    @Test
    void shouldRejectAnotherLandlord() {
        mockLandlordAccess();

        landlord.setUserId(999L);

        assertThrows(AccessDeniedException.class, () ->
            service.findByFlatId(1L, PageRequest.of(0, 20), landlordAuth)
        );

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldReplaceItem() {
        mockLandlordAccess();
        mockItem();
        mockSave();

        FlatItem data = new FlatItem();
        data.setFlatId(1L);
        data.setName("Кресло");
        data.setQuantity(2);
        data.setCondition("Новое");
        data.setPhotoUrl(null);
        data.setDescription("Кресло серого цвета");
        data.setReplacementRequired(true);

        FlatItem result = service.replace(6L, data, landlordAuth);

        assertEquals(6L, result.getItemId());
        assertEquals(1L, result.getFlatId());
        assertEquals("Кресло", result.getName());
        assertEquals(2, result.getQuantity());
        assertEquals("Новое", result.getCondition());
        assertNull(result.getPhotoUrl());
        assertEquals("Кресло серого цвета", result.getDescription());
        assertTrue(result.getReplacementRequired());

        verify(itemRepository).save(item);
    }

    @Test
    void shouldPatchOnlySpecifiedFields() {
        mockLandlordAccess();
        mockItem();
        mockSave();

        FlatItem data = new FlatItem();
        data.setQuantity(3);
        data.setReplacementRequired(null);

        item.setReplacementRequired(true);

        FlatItem result = service.patch(6L, data, landlordAuth);

        assertEquals(3, result.getQuantity());
        assertEquals("Диван", result.getName());
        assertEquals("Хорошее состояние", result.getCondition());
        assertEquals("Угловой диван", result.getDescription());
        assertTrue(result.getReplacementRequired());

        verify(itemRepository).save(item);
    }

    @Test
    void shouldUpdateReplacementRequiredToFalse() {
        mockLandlordAccess();
        mockItem();
        mockSave();

        item.setReplacementRequired(true);

        FlatItem data = new FlatItem();
        data.setReplacementRequired(false);

        FlatItem result = service.patch(6L, data, landlordAuth);

        assertFalse(result.getReplacementRequired());

        verify(itemRepository).save(item);
    }

    @Test
    void shouldRejectFlatModification() {
        mockLandlordAccess();
        mockItem();

        FlatItem data = new FlatItem();
        data.setFlatId(999L);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.patch(6L, data, landlordAuth)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(1L, item.getFlatId());

        verify(itemRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidQuantity() {
        mockLandlordAccess();

        item.setQuantity(0);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(item, landlordAuth)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(itemRepository, never()).save(any());
    }

    @Test
    void shouldRejectEmptyName() {
        mockLandlordAccess();

        item.setName("   ");

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(item, landlordAuth)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(itemRepository, never()).save(any());
    }

    @Test
    void shouldRejectEmptyCondition() {
        mockLandlordAccess();

        item.setCondition("");

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.create(item, landlordAuth)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(itemRepository, never()).save(any());
    }

    @Test
    void shouldRejectNonexistentFlat() {
        when(flatRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
            service.create(item, landlordAuth)
        );

        verifyNoInteractions(itemRepository);
    }

    @Test
    void shouldRejectNonexistentItem() {
        when(itemRepository.findById(6L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () ->
            service.get(6L, landlordAuth)
        );
    }

    @Test
    void shouldDeleteItem() {
        mockLandlordAccess();
        mockItem();

        service.delete(6L, landlordAuth);

        verify(itemRepository).delete(item);
    }

    @Test
    void shouldRejectDeletionByAnotherLandlord() {
        mockLandlordAccess();
        mockItem();

        landlord.setUserId(999L);

        assertThrows(AccessDeniedException.class, () ->
            service.delete(6L, landlordAuth)
        );

        verify(itemRepository, never()).delete(any());
    }

    @Test
    void shouldRejectUnauthenticatedUser() {
        assertThrows(AccessDeniedException.class, () ->
            service.create(item, null)
        );

        verifyNoInteractions(flatRepository);
        verifyNoInteractions(itemRepository);
    }
}
