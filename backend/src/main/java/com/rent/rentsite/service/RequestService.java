package com.rent.rentsite.service;

import com.rent.rentsite.entity.*;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.entity.enums.RequestStatus;
import com.rent.rentsite.repository.*;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequestService {

    private final RequestRepository requestRepository;
    private final FlatRepository flatRepository;
    private final LandlordRepository landlordRepository;
    private final TenantRepository tenantRepository;
    private final RentRepository rentRepository;

    public RequestService(
        RequestRepository requestRepository,
        FlatRepository flatRepository,
        LandlordRepository landlordRepository,
        TenantRepository tenantRepository,
        RentRepository rentRepository
    ) {
        this.requestRepository = requestRepository;
        this.flatRepository = flatRepository;
        this.landlordRepository = landlordRepository;
        this.tenantRepository = tenantRepository;
        this.rentRepository = rentRepository;
    }

    @Transactional(readOnly = true)
    public Page<Request> list(
        Long flatId,
        Long tenantId,
        RequestStatus status,
        Pageable pageable,
        Authentication authentication
    ) {
        Long userId = getUserId(authentication);

        boolean landlord = hasRole(authentication, "LANDLORD");
        boolean tenant = hasRole(authentication, "TENANT");

        if (!landlord && !tenant) {
            throw new AccessDeniedException(
                "Недостаточно прав для просмотра заявок"
            );
        }

        Specification<Request> specification = (root, query, cb) -> {
            Predicate access;

            if (landlord) {
                var subquery = query.subquery(Long.class);

                var flat = subquery.from(Flat.class);
                var owner = subquery.from(Landlord.class);

                subquery
                    .select(flat.<Long>get("flatId"))
                    .where(
                        cb.equal(
                            flat.get("landlordId"),
                            owner.get("landlordId")
                        ),
                        cb.equal(owner.get("userId"), userId)
                    );

                access = root.get("flatId").in(subquery);
            } else {
                var subquery = query.subquery(Long.class);
                var renter = subquery.from(Tenant.class);

                subquery
                    .select(renter.<Long>get("tenantId"))
                    .where(cb.equal(renter.get("userId"), userId));

                access = root.get("tenantId").in(subquery);
            }

            if (flatId != null) {
                return cb.and(access, cb.equal(root.get("flatId"), flatId));
            }

            if (tenantId != null) {
                return cb.and(access, cb.equal(root.get("tenantId"), tenantId));
            }

            if (status != null) {
                return cb.and(access, cb.equal(root.get("status"), status));
            }

            return access;
        };

        return requestRepository.findAll(specification, pageable);
    }

    @Transactional(readOnly = true)
    public Request get(Long requestId, Authentication authentication) {
        Request request = findRequest(requestId);

        checkAccess(request, authentication);

        return request;
    }

    @Transactional
    public Request create(
        Long flatId,
        Long tenantId,
        String description,
        Authentication authentication
    ) {
        Request request = new Request();

        request.setFlatId(flatId);
        request.setTenantId(tenantId);

        checkAccess(request, authentication);

        boolean activeRent = rentRepository.existsByFlatIdAndTenantIdAndStatus(
            flatId,
            tenantId,
            RentStatus.active
        );

        if (!activeRent) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Для создания заявки необходима активная аренда"
            );
        }

        validateDescription(description);

        request.setDescription(description);
        request.setStatus(RequestStatus.new_);

        return requestRepository.save(request);
    }

    @Transactional
    public Request update(
        Long requestId,
        Long flatId,
        Long tenantId,
        String description,
        RequestStatus status,
        Authentication authentication
    ) {
        Request request = findRequestForUpdate(requestId);

        checkLandlordAccess(request, authentication);
        checkOpen(request);

        if (flatId != null && !Objects.equals(flatId, request.getFlatId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Нельзя изменять квартиру существующей заявки"
            );
        }

        if (
            tenantId != null && !Objects.equals(tenantId, request.getTenantId())
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Нельзя изменять арендатора существующей заявки"
            );
        }

        if (description != null) {
            validateDescription(description);
            request.setDescription(description);
        }

        if (status != null) {
            applyStatusTransition(request, status);
        }

        return requestRepository.save(request);
    }

    @Transactional
    public Request changeStatus(
        Long requestId,
        RequestStatus status,
        Authentication authentication
    ) {
        Request request = findRequestForUpdate(requestId);

        checkLandlordAccess(request, authentication);

        applyStatusTransition(request, status);

        return requestRepository.save(request);
    }

    @Transactional
    public void delete(Long requestId, Authentication authentication) {
        Request request = findRequestForUpdate(requestId);

        checkLandlordAccess(request, authentication);
        checkOpen(request);

        requestRepository.delete(request);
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

    private void checkLandlordAccess(
        Request request,
        Authentication authentication
    ) {
        if (!hasRole(authentication, "LANDLORD")) {
            throw new AccessDeniedException(
                "Изменять заявки может только арендодатель"
            );
        }

        checkAccess(request, authentication);
    }

    private void checkOpen(Request request) {
        if (
            request.getStatus() != RequestStatus.new_ &&
            request.getStatus() != RequestStatus.pending
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Нельзя изменять или удалять закрытую заявку"
            );
        }
    }

    private void validateDescription(String description) {
        if (description == null || description.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Описание заявки не должно быть пустым"
            );
        }
    }

    private void applyStatusTransition(Request request, RequestStatus next) {
        Set<RequestStatus> allowed = switch (request.getStatus()) {
            case new_ -> Set.of(RequestStatus.pending, RequestStatus.rejected);
            case pending -> Set.of(RequestStatus.done, RequestStatus.rejected);
            case done, rejected -> Set.of();
        };

        if (!allowed.contains(next)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Недопустимый переход " + request.getStatus() + " -> " + next
            );
        }

        request.setStatus(next);

        if (next == RequestStatus.done || next == RequestStatus.rejected) {
            request.setResolvedAt(LocalDateTime.now());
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
