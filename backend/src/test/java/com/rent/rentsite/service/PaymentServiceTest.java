package com.rent.rentsite.service;

import com.rent.rentsite.entity.Flat;
import com.rent.rentsite.entity.Landlord;
import com.rent.rentsite.entity.Payment;
import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.Tenant;
import com.rent.rentsite.entity.enums.PaymentStatus;
import com.rent.rentsite.repository.FlatRepository;
import com.rent.rentsite.repository.LandlordRepository;
import com.rent.rentsite.repository.PaymentRepository;
import com.rent.rentsite.repository.RentRepository;
import com.rent.rentsite.repository.TenantRepository;

import jakarta.persistence.EntityNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    private final PaymentRepository paymentRepository =
            mock(PaymentRepository.class);

    private final FlatRepository flatRepository =
            mock(FlatRepository.class);

    private final RentRepository rentRepository =
            mock(RentRepository.class);

    private final LandlordRepository landlordRepository =
            mock(LandlordRepository.class);

    private final TenantRepository tenantRepository =
            mock(TenantRepository.class);

    private final PaymentService paymentService =
            new PaymentService(
                    paymentRepository,
                    flatRepository,
                    rentRepository,
                    landlordRepository,
                    tenantRepository
            );

    private Payment payment;

    @BeforeEach
    void setUp() {
        payment = new Payment();
        payment.setPaymentId(1L);
        payment.setRentId(2L);

        Rent rent = new Rent();
        rent.setFlatId(3L);
        rent.setTenantId(4L);

        Flat flat = new Flat();
        flat.setLandlordId(5L);

        Landlord landlord = new Landlord();
        landlord.setUserId(6L);

        Tenant tenant = new Tenant();
        tenant.setUserId(7L);

        when(paymentRepository.findById(1L))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(rentRepository.findById(2L))
                .thenReturn(Optional.of(rent));

        when(flatRepository.findById(3L))
                .thenReturn(Optional.of(flat));

        when(landlordRepository.findById(5L))
                .thenReturn(Optional.of(landlord));

        when(tenantRepository.findById(4L))
                .thenReturn(Optional.of(tenant));
    }

    private Authentication createAuthentication(
            Long userId,
            String role
    ) {
        return new UsernamePasswordAuthenticationToken(
                String.valueOf(userId),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
    }

    @Test
    void newPayment_shouldHavePendingStatus() {
        Payment newPayment = new Payment();

        assertEquals(
                PaymentStatus.pending,
                newPayment.getStatus()
        );
    }

    @Test
    void create_shouldSetPendingStatus_whenLandlordCreatesPayment() {
        Authentication authentication =
                createAuthentication(6L, "LANDLORD");

        payment.setStatus(PaymentStatus.confirmed);

        Payment result = paymentService.create(
                payment,
                authentication
        );

        assertEquals(PaymentStatus.pending, result.getStatus());

        verify(paymentRepository).save(payment);
    }

    @Test
    void create_shouldSetPendingStatus_whenTenantCreatesPayment() {
        Authentication authentication =
                createAuthentication(7L, "TENANT");

        Payment result = paymentService.create(
                payment,
                authentication
        );

        assertEquals(PaymentStatus.pending, result.getStatus());

        verify(paymentRepository).save(payment);
    }

    @Test
    void create_shouldThrowException_whenLandlordDoesNotOwnRent() {
        Authentication authentication =
                createAuthentication(8L, "LANDLORD");

        assertThrows(
                AccessDeniedException.class,
                () -> paymentService.create(payment, authentication)
        );

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void create_shouldThrowException_whenTenantDoesNotOwnRent() {
        Authentication authentication =
                createAuthentication(8L, "TENANT");

        assertThrows(
                AccessDeniedException.class,
                () -> paymentService.create(payment, authentication)
        );

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void confirm_shouldSetConfirmedStatus_whenLandlordOwnsRent() {
        Authentication authentication =
                createAuthentication(6L, "LANDLORD");

        Payment result = paymentService.confirm(1L, authentication);

        assertEquals(PaymentStatus.confirmed, result.getStatus());

        verify(paymentRepository).save(payment);
    }

    @Test
    void confirm_shouldThrowException_whenUserIsTenant() {
        Authentication authentication =
                createAuthentication(7L, "TENANT");

        assertThrows(
                AccessDeniedException.class,
                () -> paymentService.confirm(1L, authentication)
        );

        assertEquals(PaymentStatus.pending, payment.getStatus());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void confirm_shouldThrowException_whenLandlordDoesNotOwnRent() {
        Authentication authentication =
                createAuthentication(8L, "LANDLORD");

        assertThrows(
                AccessDeniedException.class,
                () -> paymentService.confirm(1L, authentication)
        );

        assertEquals(PaymentStatus.pending, payment.getStatus());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void confirm_shouldNotSavePaymentAgain_whenAlreadyConfirmed() {
        Authentication authentication =
                createAuthentication(6L, "LANDLORD");

        payment.setStatus(PaymentStatus.confirmed);

        Payment result = paymentService.confirm(1L, authentication);

        assertEquals(PaymentStatus.confirmed, result.getStatus());

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void confirm_shouldThrowException_whenPaymentDoesNotExist() {
        Authentication authentication =
                createAuthentication(6L, "LANDLORD");

        when(paymentRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                EntityNotFoundException.class,
                () -> paymentService.confirm(99L, authentication)
        );

        verify(paymentRepository, never()).save(any(Payment.class));
    }
}