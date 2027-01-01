package com.rent.rentsite.service;

import com.rent.rentsite.entity.*;
import com.rent.rentsite.repository.*;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class RentAccessService {

    private final FlatRepository flatRepository;
    private final LandlordRepository landlordRepository;
    private final TenantRepository tenantRepository;

    public RentAccessService(
            FlatRepository flatRepository,
            LandlordRepository landlordRepository,
            TenantRepository tenantRepository
    ) {
        this.flatRepository = flatRepository;
        this.landlordRepository = landlordRepository;
        this.tenantRepository = tenantRepository;
    }

    public void checkLandlordAccess(
            Long flatId,
            Authentication authentication
    ) {
        Long userId = getUserId(authentication);

        if (!hasRole(authentication, "LANDLORD")) {
            throw new AccessDeniedException(
                    "Управлять арендой может только арендодатель"
            );
        }

        boolean ownsFlat = flatRepository
                .findById(flatId)
                .flatMap(flat -> landlordRepository.findById(
                        flat.getLandlordId()
                ))
                .map(landlord -> userId.equals(landlord.getUserId()))
                .orElse(false);

        if (!ownsFlat) {
            throw new AccessDeniedException(
                    "Квартира не принадлежит арендодателю"
            );
        }
    }

    public void checkReadAccess(
            Rent rent,
            Authentication authentication
    ) {
        Long userId = getUserId(authentication);

        if (hasRole(authentication, "LANDLORD")) {
            checkLandlordAccess(
                    rent.getFlatId(),
                    authentication
            );

            return;
        }

        if (hasRole(authentication, "TENANT")
                && rent.getTenantId() != null) {
            boolean ownsRent = tenantRepository
                    .findById(rent.getTenantId())
                    .map(tenant -> userId.equals(tenant.getUserId()))
                    .orElse(false);

            if (ownsRent) {
                return;
            }
        }

        throw new AccessDeniedException(
                "Недостаточно прав для просмотра аренды"
        );
    }

    public Specification<Rent> accessSpecification(
            Authentication authentication
    ) {
        Long userId = getUserId(authentication);

        if (hasRole(authentication, "LANDLORD")) {
            return (root, query, cb) -> {
                var subquery = query.subquery(Long.class);

                var flat = subquery.from(Flat.class);
                var landlord = subquery.from(Landlord.class);

                subquery.select(flat.<Long>get("flatId"))
                        .where(
                                cb.equal(
                                        flat.get("landlordId"),
                                        landlord.get("landlordId")
                                ),
                                cb.equal(
                                        landlord.get("userId"),
                                        userId
                                )
                        );

                return root.get("flatId").in(subquery);
            };
        }

        if (hasRole(authentication, "TENANT")) {
            return (root, query, cb) -> {
                var subquery = query.subquery(Long.class);
                var tenant = subquery.from(Tenant.class);

                subquery.select(tenant.<Long>get("tenantId"))
                        .where(cb.equal(
                                tenant.get("userId"),
                                userId
                        ));

                return root.get("tenantId").in(subquery);
            };
        }

        throw new AccessDeniedException(
                "Недостаточно прав для просмотра аренды"
        );
    }

    public void checkTenantExists(Long tenantId) {
        if (tenantId != null
                && !tenantRepository.existsById(tenantId)) {
            throw new EntityNotFoundException(
                    "Tenant " + tenantId + " not found"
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
}