package com.rent.rentsite.service;

import com.rent.rentsite.entity.Flat;
import com.rent.rentsite.entity.FlatMedia;
import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.Tenant;
import com.rent.rentsite.entity.enums.MediaType;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.FlatMediaRepository;
import com.rent.rentsite.repository.FlatRepository;
import com.rent.rentsite.repository.LandlordRepository;
import com.rent.rentsite.repository.RentRepository;
import com.rent.rentsite.repository.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FlatMediaService {

    private final FlatMediaRepository flatMediaRepository;
    private final FlatRepository flatRepository;
    private final LandlordRepository landlordRepository;
    private final TenantRepository tenantRepository;
    private final RentRepository rentRepository;

    public FlatMediaService(
        FlatMediaRepository flatMediaRepository,
        FlatRepository flatRepository,
        LandlordRepository landlordRepository,
        TenantRepository tenantRepository,
        RentRepository rentRepository
    ) {
        this.flatMediaRepository = flatMediaRepository;
        this.flatRepository = flatRepository;
        this.landlordRepository = landlordRepository;
        this.tenantRepository = tenantRepository;
        this.rentRepository = rentRepository;
    }

    @Transactional
    public FlatMedia create(
        Long flatId,
        String fileUrl,
        MediaType mediaType,
        Authentication authentication
    ) {
        Flat flat = flatRepository
            .findById(flatId)
            .orElseThrow(() ->
                new EntityNotFoundException("Flat " + flatId + " not found")
            );

        Long userId = getUserId(authentication);

        if (hasRole(authentication, "LANDLORD")) {
            checkLandlordAccess(flat, userId);
        } else if (hasRole(authentication, "TENANT")) {
            checkTenantAccess(flatId, userId);
        } else {
            throw new AccessDeniedException(
                "Недостаточно прав для добавления медиа"
            );
        }

        FlatMedia media = new FlatMedia();
        media.setFlat(flat);
        media.setFileUrl(fileUrl);
        media.setMediaType(mediaType);

        return flatMediaRepository.save(media);
    }

    @Transactional(readOnly = true)
    public Page<FlatMedia> findByRentId(
        Long rentId,
        Long flatId,
        Pageable pageable
    ) {
        Rent rent = rentRepository
            .findById(rentId)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + rentId + " not found")
            );

        if (flatId != null && !flatId.equals(rent.getFlatId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Аренда не относится к указанной квартире"
            );
        }

        return flatMediaRepository.findByFlat_FlatIdAndCreatedAtBetween(
            rent.getFlatId(),
            rent.getStartAt(),
            rent.getEndAt(),
            pageable
        );
    }

    private void checkLandlordAccess(Flat flat, Long userId) {
        boolean ownsFlat = landlordRepository
            .findById(flat.getLandlordId())
            .map(landlord -> userId.equals(landlord.getUserId()))
            .orElse(false);

        if (!ownsFlat) {
            throw new AccessDeniedException(
                "Квартира не принадлежит арендодателю"
            );
        }
    }

    private void checkTenantAccess(Long flatId, Long userId) {
        Tenant tenant = tenantRepository
            .findByUserId(userId)
            .orElseThrow(() ->
                new AccessDeniedException("Профиль арендатора не найден")
            );

        boolean hasActiveRent =
            rentRepository.existsByFlatIdAndTenantIdAndStatus(
                flatId,
                tenant.getTenantId(),
                RentStatus.active
            );

        if (!hasActiveRent) {
            throw new AccessDeniedException(
                "У арендатора нет активной аренды этой квартиры"
            );
        }
    }

    private Long getUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Требуется аутентификация");
        }

        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException(
                "Некорректный идентификатор пользователя"
            );
        }
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication
            .getAuthorities()
            .stream()
            .anyMatch(authority ->
                authority.getAuthority().equals("ROLE_" + role)
            );
    }
}
