package com.rent.rentsite.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.rent.rentsite.entity.*;
import com.rent.rentsite.entity.enums.DocType;
import com.rent.rentsite.entity.enums.RentPeriod;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RentAmendmentServiceTest {

    @Mock
    private RentAmendmentRepository amendmentRepository;

    @Mock
    private RentRepository rentRepository;

    @Mock
    private FlatRepository flatRepository;

    @Mock
    private LandlordRepository landlordRepository;

    @Mock
    private ContractRepository contractRepository;

    @InjectMocks
    private RentAmendmentService service;

    private Rent rent;
    private Flat flat;
    private Landlord landlord;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        rent = new Rent();
        rent.setRentId(1L);
        rent.setFlatId(2L);
        rent.setTenantId(3L);
        rent.setStatus(RentStatus.active);
        rent.setRentAmount(new BigDecimal("30000"));
        rent.setDepositAmount(new BigDecimal("20000"));
        rent.setRentPeriod(RentPeriod.monthly);
        rent.setStartAt(LocalDateTime.of(2026, 12, 1, 12, 0));
        rent.setEndAt(LocalDateTime.of(2027, 6, 1, 12, 0));

        flat = new Flat();
        flat.setFlatId(2L);
        flat.setLandlordId(4L);

        landlord = new Landlord();
        landlord.setLandlordId(4L);
        landlord.setUserId(5L);

        authentication = new UsernamePasswordAuthenticationToken(
            "5",
            null,
            List.of(new SimpleGrantedAuthority("ROLE_LANDLORD"))
        );
    }

    private void mockRentAccess() {
        when(rentRepository.findForUpdateByRentId(1L)).thenReturn(
            Optional.of(rent)
        );

        when(flatRepository.findById(2L)).thenReturn(Optional.of(flat));

        when(landlordRepository.findById(4L)).thenReturn(Optional.of(landlord));
    }

    private void mockAmendmentSave() {
        when(amendmentRepository.save(any(RentAmendment.class))).thenAnswer(
            invocation -> invocation.getArgument(0)
        );
    }

    private RentAmendment create(
        BigDecimal rentAmount,
        BigDecimal depositAmount,
        LocalDateTime endAt,
        RentPeriod rentPeriod
    ) {
        return service.create(
            1L,
            null,
            null,
            "Тестовое соглашение",
            rentAmount,
            depositAmount,
            endAt,
            rentPeriod,
            authentication
        );
    }

    @Test
    void shouldCreateAmendmentAndUpdateRentAmount() {
        mockRentAccess();
        mockAmendmentSave();

        BigDecimal newAmount = new BigDecimal("35000");

        RentAmendment amendment = create(newAmount, null, null, null);

        assertEquals(newAmount, rent.getRentAmount());
        assertEquals(1L, amendment.getRentId());
        assertEquals(LocalDate.now(), amendment.getChangeDate());

        assertEquals(1, amendment.getChanges().size());

        assertEquals(
            new BigDecimal("30000"),
            amendment.getChanges().get("rent_amount").get("old")
        );

        assertEquals(
            newAmount,
            amendment.getChanges().get("rent_amount").get("new")
        );

        verify(rentRepository).save(rent);
        verify(amendmentRepository).save(amendment);
    }

    @Test
    void shouldUpdateMultipleFields() {
        mockRentAccess();
        mockAmendmentSave();

        BigDecimal newAmount = new BigDecimal("35000");
        BigDecimal newDeposit = new BigDecimal("25000");

        LocalDateTime newEndAt = LocalDateTime.of(2027, 12, 1, 12, 0);

        RentAmendment amendment = create(
            newAmount,
            newDeposit,
            newEndAt,
            RentPeriod.daily
        );

        assertEquals(newAmount, rent.getRentAmount());
        assertEquals(newDeposit, rent.getDepositAmount());
        assertEquals(newEndAt, rent.getEndAt());
        assertEquals(RentPeriod.daily, rent.getRentPeriod());

        assertEquals(4, amendment.getChanges().size());

        assertEquals(
            new BigDecimal("20000"),
            amendment.getChanges().get("deposit_amount").get("old")
        );

        assertEquals(
            newDeposit,
            amendment.getChanges().get("deposit_amount").get("new")
        );

        assertEquals(
            "2027-06-01T12:00",
            amendment.getChanges().get("end_at").get("old")
        );

        assertEquals(
            newEndAt.toString(),
            amendment.getChanges().get("end_at").get("new")
        );

        assertEquals(
            "monthly",
            amendment.getChanges().get("rent_period").get("old")
        );

        assertEquals(
            "daily",
            amendment.getChanges().get("rent_period").get("new")
        );

        verify(rentRepository).save(rent);
        verify(amendmentRepository).save(amendment);
    }

    @Test
    void shouldHandlePreviouslyNullDeposit() {
        mockRentAccess();
        mockAmendmentSave();

        rent.setDepositAmount(null);

        BigDecimal newDeposit = new BigDecimal("15000");

        RentAmendment amendment = create(null, newDeposit, null, null);

        assertEquals(newDeposit, rent.getDepositAmount());

        assertNull(amendment.getChanges().get("deposit_amount").get("old"));

        assertEquals(
            newDeposit,
            amendment.getChanges().get("deposit_amount").get("new")
        );

        assertTrue(
            amendment.getChanges().get("deposit_amount").containsKey("old")
        );
    }

    @Test
    void shouldNotSaveUnchangedFields() {
        mockRentAccess();
        mockAmendmentSave();

        RentAmendment amendment = create(
            new BigDecimal("30000.00"),
            new BigDecimal("25000"),
            rent.getEndAt(),
            RentPeriod.monthly
        );

        assertEquals(1, amendment.getChanges().size());

        assertTrue(amendment.getChanges().containsKey("deposit_amount"));
        assertFalse(amendment.getChanges().containsKey("rent_amount"));
        assertFalse(amendment.getChanges().containsKey("end_at"));
        assertFalse(amendment.getChanges().containsKey("rent_period"));
    }

    @Test
    void shouldRejectEmptyAmendment() {
        mockRentAccess();

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> create(null, null, null, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectAmendmentWithoutActualChanges() {
        mockRentAccess();

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () ->
                create(
                    new BigDecimal("30000.00"),
                    new BigDecimal("20000.00"),
                    rent.getEndAt(),
                    RentPeriod.monthly
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectInactiveRent() {
        mockRentAccess();

        rent.setStatus(RentStatus.finished);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> create(new BigDecimal("35000"), null, null, null)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectPendingRent() {
        mockRentAccess();

        rent.setStatus(RentStatus.pending);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> create(new BigDecimal("35000"), null, null, null)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectAnotherLandlord() {
        mockRentAccess();

        landlord.setUserId(999L);

        assertThrows(AccessDeniedException.class, () ->
            create(new BigDecimal("35000"), null, null, null)
        );

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectTenant() {
        when(rentRepository.findForUpdateByRentId(1L)).thenReturn(
            Optional.of(rent)
        );

        authentication = new UsernamePasswordAuthenticationToken(
            "5",
            null,
            List.of(new SimpleGrantedAuthority("ROLE_TENANT"))
        );

        assertThrows(AccessDeniedException.class, () ->
            create(new BigDecimal("35000"), null, null, null)
        );

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectNonexistentRent() {
        when(rentRepository.findForUpdateByRentId(1L)).thenReturn(
            Optional.empty()
        );

        assertThrows(EntityNotFoundException.class, () ->
            create(new BigDecimal("35000"), null, null, null)
        );

        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectNegativeRentAmount() {
        mockRentAccess();

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> create(new BigDecimal("-1000"), null, null, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectZeroDeposit() {
        mockRentAccess();

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> create(null, BigDecimal.ZERO, null, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectInvalidEndDate() {
        mockRentAccess();

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> create(null, null, rent.getStartAt().minusDays(1), null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectFutureChangeDate() {
        mockRentAccess();

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () ->
                service.create(
                    1L,
                    null,
                    LocalDate.now().plusDays(1),
                    "Будущее изменение",
                    new BigDecimal("35000"),
                    null,
                    null,
                    null,
                    authentication
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldRejectWrongContractType() {
        mockRentAccess();

        Contract contract = new Contract();
        contract.setContractId(10L);
        contract.setDocType(DocType.rent);

        when(contractRepository.findById(10L)).thenReturn(
            Optional.of(contract)
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () ->
                service.create(
                    1L,
                    10L,
                    null,
                    "Тестовое соглашение",
                    new BigDecimal("35000"),
                    null,
                    null,
                    null,
                    authentication
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verify(rentRepository, never()).save(any());
        verifyNoInteractions(amendmentRepository);
    }

    @Test
    void shouldAcceptAmendmentContract() {
        mockRentAccess();
        mockAmendmentSave();

        Contract contract = new Contract();
        contract.setContractId(10L);
        contract.setDocType(DocType.amendment);

        when(contractRepository.findById(10L)).thenReturn(
            Optional.of(contract)
        );

        RentAmendment amendment = service.create(
            1L,
            10L,
            null,
            "Тестовое соглашение",
            new BigDecimal("35000"),
            null,
            null,
            null,
            authentication
        );

        assertEquals(10L, amendment.getContractId());

        verify(rentRepository).save(rent);
        verify(amendmentRepository).save(amendment);
    }
}
