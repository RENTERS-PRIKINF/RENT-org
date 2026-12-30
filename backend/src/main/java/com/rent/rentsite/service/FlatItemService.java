package com.rent.rentsite.service;

import com.rent.rentsite.entity.Flat;
import com.rent.rentsite.entity.FlatItem;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.*;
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
public class FlatItemService {

    private final FlatItemRepository itemRepository;
    private final FlatRepository flatRepository;
    private final LandlordRepository landlordRepository;
    private final TenantRepository tenantRepository;
    private final RentRepository rentRepository;

    public FlatItemService(
        FlatItemRepository itemRepository,
        FlatRepository flatRepository,
        LandlordRepository landlordRepository,
        TenantRepository tenantRepository,
        RentRepository rentRepository
    ) {
        this.itemRepository = itemRepository;
        this.flatRepository = flatRepository;
        this.landlordRepository = landlordRepository;
        this.tenantRepository = tenantRepository;
        this.rentRepository = rentRepository;
    }

    @Transactional(readOnly = true)
    public Page<FlatItem> findByFlatId(
        Long flatId,
        Pageable pageable,
        Authentication authentication
    ) {
        checkAccess(flatId, authentication, false);

        return itemRepository.findByFlatId(flatId, pageable);
    }

    @Transactional(readOnly = true)
    public FlatItem get(Long itemId, Authentication authentication) {
        FlatItem item = findItem(itemId);

        checkAccess(item.getFlatId(), authentication, false);

        return item;
    }

    @Transactional
    public FlatItem create(FlatItem item, Authentication authentication) {
        checkAccess(item.getFlatId(), authentication, true);

        item.setItemId(null);

        if (item.getReplacementRequired() == null) {
            item.setReplacementRequired(false);
        }

        validateItem(item);

        return itemRepository.save(item);
    }

    @Transactional
    public FlatItem replace(
        Long itemId,
        FlatItem data,
        Authentication authentication
    ) {
        FlatItem item = findItem(itemId);

        checkAccess(item.getFlatId(), authentication, true);
        checkFlatModification(item, data.getFlatId());

        item.setName(data.getName());
        item.setQuantity(data.getQuantity());
        item.setCondition(data.getCondition());
        item.setPhotoUrl(data.getPhotoUrl());
        item.setDescription(data.getDescription());

        item.setReplacementRequired(
            Boolean.TRUE.equals(data.getReplacementRequired())
        );

        validateItem(item);

        return itemRepository.save(item);
    }

    @Transactional
    public FlatItem patch(
        Long itemId,
        FlatItem data,
        Authentication authentication
    ) {
        FlatItem item = findItem(itemId);

        checkAccess(item.getFlatId(), authentication, true);
        checkFlatModification(item, data.getFlatId());

        if (data.getName() != null) {
            item.setName(data.getName());
        }

        if (data.getQuantity() != null) {
            item.setQuantity(data.getQuantity());
        }

        if (data.getCondition() != null) {
            item.setCondition(data.getCondition());
        }

        if (data.getPhotoUrl() != null) {
            item.setPhotoUrl(data.getPhotoUrl());
        }

        if (data.getDescription() != null) {
            item.setDescription(data.getDescription());
        }

        if (data.getReplacementRequired() != null) {
            item.setReplacementRequired(data.getReplacementRequired());
        }

        validateItem(item);

        return itemRepository.save(item);
    }

    @Transactional
    public void delete(Long itemId, Authentication authentication) {
        FlatItem item = findItem(itemId);

        checkAccess(item.getFlatId(), authentication, true);

        itemRepository.delete(item);
    }

    private FlatItem findItem(Long itemId) {
        return itemRepository
            .findById(itemId)
            .orElseThrow(() ->
                new EntityNotFoundException("FlatItem " + itemId + " not found")
            );
    }

    private void checkFlatModification(FlatItem item, Long flatId) {
        if (flatId != null && !flatId.equals(item.getFlatId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Нельзя изменить квартиру, к которой относится имущество"
            );
        }
    }

    private void validateItem(FlatItem item) {
        if (
            item.getName() == null ||
            item.getName().isBlank() ||
            item.getName().length() > 255
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Некорректное наименование имущества"
            );
        }

        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Количество должно быть положительным"
            );
        }

        if (item.getCondition() == null || item.getCondition().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Необходимо указать состояние имущества"
            );
        }

        if (item.getPhotoUrl() != null && item.getPhotoUrl().length() > 500) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Слишком длинная ссылка на фотографию"
            );
        }
    }

    private void checkAccess(
        Long flatId,
        Authentication authentication,
        boolean writeAccess
    ) {
        Long userId = getUserId(authentication);

        Flat flat = flatRepository
            .findById(flatId)
            .orElseThrow(() ->
                new EntityNotFoundException("Flat " + flatId + " not found")
            );

        if (hasRole(authentication, "LANDLORD")) {
            boolean ownsFlat = landlordRepository
                .findById(flat.getLandlordId())
                .map(landlord -> userId.equals(landlord.getUserId()))
                .orElse(false);

            if (ownsFlat) {
                return;
            }
        }

        if (!writeAccess && hasRole(authentication, "TENANT")) {
            boolean hasActiveRent = tenantRepository
                .findByUserId(userId)
                .map(tenant ->
                    rentRepository.existsByFlatIdAndTenantIdAndStatus(
                        flatId,
                        tenant.getTenantId(),
                        RentStatus.active
                    )
                )
                .orElse(false);

            if (hasActiveRent) {
                return;
            }
        }

        throw new AccessDeniedException(
            "Недостаточно прав для работы с имуществом квартиры"
        );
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
