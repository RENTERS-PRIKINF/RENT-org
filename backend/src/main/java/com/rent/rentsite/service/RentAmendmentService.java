package com.rent.rentsite.service;

import com.rent.rentsite.entity.Contract;
import com.rent.rentsite.entity.Rent;
import com.rent.rentsite.entity.RentAmendment;
import com.rent.rentsite.entity.enums.DocType;
import com.rent.rentsite.entity.enums.RentPeriod;
import com.rent.rentsite.entity.enums.RentStatus;
import com.rent.rentsite.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RentAmendmentService {

    private final RentAmendmentRepository amendmentRepository;
    private final RentRepository rentRepository;
    private final FlatRepository flatRepository;
    private final LandlordRepository landlordRepository;
    private final ContractRepository contractRepository;

    public RentAmendmentService(
        RentAmendmentRepository amendmentRepository,
        RentRepository rentRepository,
        FlatRepository flatRepository,
        LandlordRepository landlordRepository,
        ContractRepository contractRepository
    ) {
        this.amendmentRepository = amendmentRepository;
        this.rentRepository = rentRepository;
        this.flatRepository = flatRepository;
        this.landlordRepository = landlordRepository;
        this.contractRepository = contractRepository;
    }

    @Transactional
    public RentAmendment create(
        Long rentId,
        Long contractId,
        LocalDate changeDate,
        String description,
        BigDecimal rentAmount,
        BigDecimal depositAmount,
        LocalDateTime endAt,
        RentPeriod rentPeriod,
        Authentication authentication
    ) {
        Rent rent = rentRepository
            .findForUpdateByRentId(rentId)
            .orElseThrow(() ->
                new EntityNotFoundException("Rent " + rentId + " not found")
            );

        checkLandlordAccess(rent, authentication);

        if (rent.getStatus() != RentStatus.active) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Допсоглашение можно создать только для активной аренды"
            );
        }

        LocalDate today = LocalDate.now();

        if (changeDate != null && !changeDate.equals(today)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Дата вступления изменений в силу должна быть текущей"
            );
        }

        validateContract(contractId);

        validateAmount(rentAmount, "Стоимость аренды");
        validateAmount(depositAmount, "Размер депозита");

        if (endAt != null && !endAt.isAfter(rent.getStartAt())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Дата окончания должна быть позже даты начала аренды"
            );
        }

        Map<String, Map<String, Object>> changes = new LinkedHashMap<>();

        if (
            rentAmount != null &&
            isAmountChanged(rent.getRentAmount(), rentAmount)
        ) {
            addChange(changes, "rent_amount", rent.getRentAmount(), rentAmount);

            rent.setRentAmount(rentAmount);
        }

        if (
            depositAmount != null &&
            isAmountChanged(rent.getDepositAmount(), depositAmount)
        ) {
            addChange(
                changes,
                "deposit_amount",
                rent.getDepositAmount(),
                depositAmount
            );

            rent.setDepositAmount(depositAmount);
        }

        if (endAt != null && !Objects.equals(rent.getEndAt(), endAt)) {
            addChange(
                changes,
                "end_at",
                rent.getEndAt().toString(),
                endAt.toString()
            );

            rent.setEndAt(endAt);
        }

        if (rentPeriod != null && rent.getRentPeriod() != rentPeriod) {
            addChange(
                changes,
                "rent_period",
                rent.getRentPeriod().name(),
                rentPeriod.name()
            );

            rent.setRentPeriod(rentPeriod);
        }

        if (changes.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Допсоглашение должно содержать хотя бы одно изменение"
            );
        }

        RentAmendment amendment = new RentAmendment();

        amendment.setRentId(rentId);
        amendment.setContractId(contractId);
        amendment.setChangeDate(today);
        amendment.setDescription(description);
        amendment.setChanges(changes);

        rentRepository.save(rent);

        return amendmentRepository.save(amendment);
    }

    private void addChange(
        Map<String, Map<String, Object>> changes,
        String field,
        Object oldValue,
        Object newValue
    ) {
        Map<String, Object> values = new LinkedHashMap<>();

        values.put("old", oldValue);
        values.put("new", newValue);

        changes.put(field, values);
    }

    private boolean isAmountChanged(BigDecimal oldValue, BigDecimal newValue) {
        return oldValue == null || oldValue.compareTo(newValue) != 0;
    }

    private void validateAmount(BigDecimal amount, String fieldName) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                fieldName + " должна быть положительной"
            );
        }
    }

    private void validateContract(Long contractId) {
        if (contractId == null) {
            return;
        }

        Contract contract = contractRepository
            .findById(contractId)
            .orElseThrow(() ->
                new EntityNotFoundException(
                    "Contract " + contractId + " not found"
                )
            );

        if (contract.getDocType() != DocType.amendment) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Документ должен иметь тип amendment"
            );
        }
    }

    private void checkLandlordAccess(Rent rent, Authentication authentication) {
        Long userId = getUserId(authentication);

        boolean isLandlord = authentication
            .getAuthorities()
            .stream()
            .anyMatch(authority ->
                authority.getAuthority().equals("ROLE_LANDLORD")
            );

        if (!isLandlord) {
            throw new AccessDeniedException(
                "Создавать допсоглашения может только арендодатель"
            );
        }

        boolean ownsRent = flatRepository
            .findById(rent.getFlatId())
            .flatMap(flat -> landlordRepository.findById(flat.getLandlordId()))
            .map(landlord -> userId.equals(landlord.getUserId()))
            .orElse(false);

        if (!ownsRent) {
            throw new AccessDeniedException(
                "Аренда не относится к объектам арендодателя"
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
}
