package com.rent.rentsite.service;

import com.rent.rentsite.entity.*;
import com.rent.rentsite.entity.enums.FlatStatus;
import com.rent.rentsite.entity.enums.PaymentDirection;
import com.rent.rentsite.entity.enums.PaymentType;
import com.rent.rentsite.entity.enums.PaymentStatus;
import com.rent.rentsite.repository.*;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final FlatRepository flatRepository;
    private final RentRepository rentRepository;
    private final LandlordRepository landlordRepository;
    private final TenantRepository tenantRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            FlatRepository flatRepository,
            RentRepository rentRepository,
            LandlordRepository landlordRepository,
            TenantRepository tenantRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.flatRepository = flatRepository;
        this.rentRepository = rentRepository;
        this.landlordRepository = landlordRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional
    public Payment create(
            Payment payment,
            Authentication authentication
    ) {
        Rent rent = findRent(payment.getRentId());
        Long userId = getUserId(authentication);

        if (hasRole(authentication, "LANDLORD")) {
            checkLandlord(rent, authentication);

        } else if (hasRole(authentication, "TENANT")) {
            boolean ownsRent = rent.getTenantId() != null
                && tenantRepository
                        .findById(rent.getTenantId())
                        .map(tenant -> userId.equals(tenant.getUserId()))
                        .orElse(false);
            if (!ownsRent) {
                throw new AccessDeniedException(
                        "Недостаточно прав для создания платежа"
                );
            }
        } else {
            throw new AccessDeniedException(
                    "Недостаточно прав для создания платежа"
            );
        }

        payment.setStatus(PaymentStatus.pending);

        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment confirm(
            Long paymentId,
            Authentication authentication
    ) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Payment " + paymentId + " not found"
                ));

        checkLandlord(
                findRent(payment.getRentId()),
                authentication
        );

        if (payment.getStatus() == PaymentStatus.confirmed) {
            return payment;
        }

        payment.setStatus(PaymentStatus.confirmed);

        return paymentRepository.save(payment);
    }

    public void checkLandlordAccess(
            Long rentId,
            Authentication authentication
    ) {
        checkLandlord(findRent(rentId), authentication);
    }

    private Rent findRent(Long rentId) {
        return rentRepository.findById(rentId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Rent " + rentId + " not found"
                ));
    }

    private void checkLandlord(
            Rent rent,
            Authentication authentication
    ) {
        Long userId = getUserId(authentication);

        if (!hasRole(authentication, "LANDLORD")) {
            throw new AccessDeniedException(
                    "Изменять и подтверждать платёж может только арендодатель"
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
                    "Платёж не относится к объектам арендодателя"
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

    @Transactional(rollbackFor = Exception.class)
    public void registerRentPaymentAndUpdateStatus(Long rentId, Long flatId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Сумма платежа должна быть положительной.");
        }

        Flat flat = flatRepository.findById(flatId)
                .orElseThrow(() -> new RuntimeException("Квартира с ID " + flatId + " не найдена"));

        Payment payment = new Payment(
                rentId,
                amount,
                PaymentType.rent,
                PaymentDirection.income,
                "Оплата аренды по договору"
        );

        paymentRepository.save(payment);

        if (flat.getStatus() == FlatStatus.available) {
            flat.setStatus(FlatStatus.rented);
            flatRepository.save(flat);
        }
    }
}