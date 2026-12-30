package com.rent.rentsite.service;

import com.rent.rentsite.entity.Request;
import com.rent.rentsite.entity.RequestMedia;
import com.rent.rentsite.entity.enums.MediaType;
import com.rent.rentsite.entity.enums.RequestStatus;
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
public class RequestMediaService {

    private final RequestMediaRepository requestMediaRepository;
    private final RequestRepository requestRepository;
    private final FlatRepository flatRepository;
    private final LandlordRepository landlordRepository;
    private final TenantRepository tenantRepository;

    public RequestMediaService(
        RequestMediaRepository requestMediaRepository,
        RequestRepository requestRepository,
        FlatRepository flatRepository,
        LandlordRepository landlordRepository,
        TenantRepository tenantRepository
    ) {
        this.requestMediaRepository = requestMediaRepository;
        this.requestRepository = requestRepository;
        this.flatRepository = flatRepository;
        this.landlordRepository = landlordRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public Page<RequestMedia> findByRequestId(
        Long requestId,
        Pageable pageable,
        Authentication authentication
    ) {
        Request request = findRequest(requestId);

        checkAccess(request, authentication);

        return requestMediaRepository.findByRequestId(requestId, pageable);
    }

    @Transactional(readOnly = true)
    public RequestMedia get(Long mediaId, Authentication authentication) {
        RequestMedia media = findMedia(mediaId);
        Request request = findRequest(media.getRequestId());

        checkAccess(request, authentication);

        return media;
    }

    @Transactional
    public RequestMedia create(
        Long requestId,
        String fileUrl,
        MediaType mediaType,
        Authentication authentication
    ) {
        Request request = findRequestForUpdate(requestId);

        checkAccess(request, authentication);
        checkRequestStatus(request);

        if (fileUrl == null || fileUrl.isBlank() || fileUrl.length() > 500) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Некорректная ссылка на медиафайл"
            );
        }

        if (mediaType == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Необходимо указать тип медиафайла"
            );
        }

        RequestMedia media = new RequestMedia();
        media.setRequestId(requestId);
        media.setFileUrl(fileUrl);
        media.setMediaType(mediaType);

        return requestMediaRepository.save(media);
    }

    @Transactional
    public void delete(Long mediaId, Authentication authentication) {
        RequestMedia media = findMedia(mediaId);

        Request request = findRequestForUpdate(media.getRequestId());

        if (!hasRole(authentication, "LANDLORD")) {
            throw new AccessDeniedException(
                "Удалять медиа может только арендодатель"
            );
        }

        checkAccess(request, authentication);
        checkRequestStatus(request);

        requestMediaRepository.delete(media);
    }

    private Request findRequest(Long requestId) {
        return requestRepository
            .findById(requestId)
            .orElseThrow(() ->
                new EntityNotFoundException(
                    "Request " + requestId + " not found"
                )
            );
    }

    private Request findRequestForUpdate(Long requestId) {
        return requestRepository
            .findForUpdateByRequestId(requestId)
            .orElseThrow(() ->
                new EntityNotFoundException(
                    "Request " + requestId + " not found"
                )
            );
    }

    private RequestMedia findMedia(Long mediaId) {
        return requestMediaRepository
            .findById(mediaId)
            .orElseThrow(() ->
                new EntityNotFoundException(
                    "RequestMedia " + mediaId + " not found"
                )
            );
    }

    private void checkRequestStatus(Request request) {
        if (
            request.getStatus() != RequestStatus.new_ &&
            request.getStatus() != RequestStatus.pending
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Нельзя изменять медиа закрытой заявки"
            );
        }
    }

    private void checkAccess(Request request, Authentication authentication) {
        Long userId = getUserId(authentication);

        if (hasRole(authentication, "LANDLORD")) {
            boolean ownsRequest = flatRepository
                .findById(request.getFlatId())
                .flatMap(flat ->
                    landlordRepository.findById(flat.getLandlordId())
                )
                .map(landlord -> userId.equals(landlord.getUserId()))
                .orElse(false);

            if (ownsRequest) {
                return;
            }
        }

        if (hasRole(authentication, "TENANT")) {
            boolean ownsRequest = tenantRepository
                .findById(request.getTenantId())
                .map(tenant -> userId.equals(tenant.getUserId()))
                .orElse(false);

            if (ownsRequest) {
                return;
            }
        }

        throw new AccessDeniedException(
            "Недостаточно прав для доступа к заявке"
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
        return (
            authentication != null &&
            authentication
                .getAuthorities()
                .stream()
                .anyMatch(authority ->
                    authority.getAuthority().equals("ROLE_" + role)
                )
        );
    }
}
